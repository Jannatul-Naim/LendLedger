package com.lendledger.service.impl;

import com.lendledger.dto.common.PageResponse;
import com.lendledger.dto.transaction.CreateItemTransactionRequest;
import com.lendledger.dto.transaction.CreateMoneyTransactionRequest;
import com.lendledger.dto.transaction.TransactionFilter;
import com.lendledger.dto.transaction.TransactionRequest;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.dto.transaction.UpdateTransactionRequest;
import com.lendledger.entity.Contact;
import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.entity.User;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.event.TransactionCreatedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.factory.TransactionFactory;
import com.lendledger.mapper.TransactionMapper;
import com.lendledger.repository.ContactRepository;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.FileStorageService;
import com.lendledger.service.TransactionService;
import com.lendledger.util.TextUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

import static com.lendledger.repository.TransactionSpecifications.dateFrom;
import static com.lendledger.repository.TransactionSpecifications.dateTo;
import static com.lendledger.repository.TransactionSpecifications.hasContact;
import static com.lendledger.repository.TransactionSpecifications.hasDirection;
import static com.lendledger.repository.TransactionSpecifications.hasStatus;
import static com.lendledger.repository.TransactionSpecifications.hasType;
import static com.lendledger.repository.TransactionSpecifications.matchesText;
import static com.lendledger.repository.TransactionSpecifications.matchesTextShared;
import static com.lendledger.repository.TransactionSpecifications.ownedBy;
import static com.lendledger.repository.TransactionSpecifications.sharedWith;

/**
 * Business logic for money and item records.
 * <ul>
 *   <li>Every lookup includes the owner id - users only see their own records.</li>
 *   <li>The contact must belong to the same user.</li>
 *   <li>New objects are built by the TransactionFactory (Factory pattern).</li>
 *   <li>Edit/delete only while PENDING_CONFIRMATION or ACTIVE (checked by the entity).</li>
 *   <li>Update 2: a new record publishes {@link TransactionCreatedEvent} (Observer) so the
 *       linked contact is asked to confirm it; the counterparty can read shared records.</li>
 * </ul>
 */
@Service
public class TransactionServiceImpl implements TransactionService {

    /** Fields the client may sort by (anything else would cause an SQL error). */
    static final Set<String> SORTABLE_FIELDS = Set.of(
            "transactionDate", "dueDate", "createdAt", "updatedAt", "status", "direction", "contact.name");

    private static final String ITEM_PHOTO_FOLDER = "items";

    private final TransactionRepository transactionRepository;
    private final ContactRepository contactRepository;
    private final UserRepository userRepository;
    private final TransactionFactory transactionFactory;
    private final TransactionMapper transactionMapper;
    private final FileStorageService fileStorageService;
    private final ApplicationEventPublisher eventPublisher;

    public TransactionServiceImpl(TransactionRepository transactionRepository,
                                  ContactRepository contactRepository,
                                  UserRepository userRepository,
                                  TransactionFactory transactionFactory,
                                  TransactionMapper transactionMapper,
                                  FileStorageService fileStorageService,
                                  ApplicationEventPublisher eventPublisher) {
        this.transactionRepository = transactionRepository;
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
        this.transactionFactory = transactionFactory;
        this.transactionMapper = transactionMapper;
        this.fileStorageService = fileStorageService;
        this.eventPublisher = eventPublisher;
    }

    // ===================== create =====================

    @Override
    @Transactional
    public TransactionResponse createMoney(Long ownerId, CreateMoneyTransactionRequest request) {
        return createAndSave(ownerId, request, null);
    }

    @Override
    @Transactional
    public TransactionResponse createItem(Long ownerId, CreateItemTransactionRequest request,
                                          MultipartFile photo) {
        // Check the contact BEFORE saving a file, so a bad request leaves no orphan photo.
        findOwnedContact(ownerId, request.contactId());

        String photoUrl = (photo != null && !photo.isEmpty())
                ? fileStorageService.storeImage(photo, ITEM_PHOTO_FOLDER)
                : null;
        return createAndSave(ownerId, request, photoUrl);
    }

    /** Shared by both create methods - the factory decides which subclass to build. */
    private TransactionResponse createAndSave(Long ownerId, TransactionRequest request, String photoUrl) {
        Contact contact = findOwnedContact(ownerId, request.contactId());
        User owner = userRepository.getReferenceById(ownerId);

        Transaction transaction = transactionRepository.save(
                transactionFactory.create(owner, contact, request, photoUrl));

        // Observer: the listener notifies the linked contact AFTER the commit succeeded.
        eventPublisher.publishEvent(new TransactionCreatedEvent(transaction.getId()));
        return transactionMapper.toResponse(transaction);
    }

    // ===================== read =====================

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> search(Long ownerId, TransactionFilter filter, Pageable pageable) {
        Specification<Transaction> spec = withFilters(ownedBy(ownerId), filter)
                .and(hasDirection(filter.direction()))
                .and(hasContact(filter.contactId()))
                .and(matchesText(filter.q()));
        return PageResponse.from(transactionRepository.findAll(spec, safePageable(pageable)),
                transactionMapper::toResponse);
    }

    /**
     * The "Shared with me" list. The direction filter is read from the VIEWER's side
     * ("I lent" = the owner borrowed), so it is flipped before it reaches the database.
     * contactId is ignored - it would point into someone else's address book.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> searchShared(Long userId, TransactionFilter filter, Pageable pageable) {
        TransactionDirection ownerDirection = filter.direction() == null ? null : filter.direction().opposite();
        Specification<Transaction> spec = withFilters(sharedWith(userId), filter)
                .and(hasDirection(ownerDirection))
                .and(matchesTextShared(filter.q()));
        return PageResponse.from(transactionRepository.findAll(spec, safePageable(pageable)),
                tx -> transactionMapper.toResponse(tx, userId));
    }

    /** The filters both lists share. Only the filters that were sent end up in the WHERE clause. */
    private Specification<Transaction> withFilters(Specification<Transaction> base, TransactionFilter filter) {
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new BusinessRuleException("'from' date must be before or equal to 'to' date");
        }
        return Specification.where(base)
                .and(hasType(filter.type()))
                .and(hasStatus(filter.status()))
                .and(dateFrom(filter.from()))
                .and(dateTo(filter.to()));
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse get(Long userId, Long transactionId) {
        Transaction transaction = transactionRepository.findVisibleTo(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", transactionId));
        return transactionMapper.toResponse(transaction, userId);
    }

    // ===================== update =====================

    @Override
    @Transactional
    public TransactionResponse update(Long ownerId, Long transactionId, UpdateTransactionRequest request) {
        Transaction transaction = findOwned(ownerId, transactionId);

        // 1) fields every record has (the entity throws if it is no longer editable)
        transaction.updateCommonDetails(request.direction(), request.transactionDate(),
                request.dueDate(), TextUtils.trimToNull(request.note()));

        // 2) fields that only one subclass has
        if (transaction instanceof MoneyTransaction money) {
            if (request.amount() == null) {
                throw new BusinessRuleException("Amount is required for a money record");
            }
            money.changeAmount(request.amount());
        } else if (transaction instanceof ItemTransaction item) {
            if (TextUtils.trimToNull(request.itemName()) == null || request.conditionGiven() == null) {
                throw new BusinessRuleException("Item name and condition are required for an item record");
            }
            item.updateItemDetails(request.itemName(), TextUtils.trimToNull(request.description()),
                    request.conditionGiven());
        }

        // saved automatically at the end of the transaction (dirty checking)
        return transactionMapper.toResponse(transaction);
    }

    // ===================== delete =====================

    @Override
    @Transactional
    public void delete(Long ownerId, Long transactionId) {
        Transaction transaction = findOwned(ownerId, transactionId);

        if (!transaction.isEditable()) {
            throw new BusinessRuleException("Only records that are PENDING_CONFIRMATION or ACTIVE can be deleted "
                    + "(this one is " + transaction.getStatus() + ")");
        }

        String photoUrl = (transaction instanceof ItemTransaction item) ? item.getPhotoUrl() : null;
        transactionRepository.delete(transaction);
        fileStorageService.delete(photoUrl);
    }

    // ===================== helpers =====================

    private Transaction findOwned(Long ownerId, Long transactionId) {
        return transactionRepository.findByIdAndOwnerId(transactionId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", transactionId));
    }

    private Contact findOwnedContact(Long ownerId, Long contactId) {
        return contactRepository.findByIdAndOwnerId(contactId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact", contactId));
    }

    /**
     * Rejects unknown sort fields and adds "id desc" as a tie-breaker so that
     * records with the same date always appear in the same order across pages.
     */
    private Pageable safePageable(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new BusinessRuleException("Cannot sort by '" + order.getProperty()
                        + "'. Allowed: " + SORTABLE_FIELDS);
            }
        }
        Sort sort = pageable.getSort().and(Sort.by(Sort.Direction.DESC, "id"));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
