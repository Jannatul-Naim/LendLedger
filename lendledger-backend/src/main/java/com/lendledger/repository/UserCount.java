package com.lendledger.repository;

/**
 * Spring Data "projection": one row of a {@code select x as userId, count(..) as total ... group by}
 * query. Spring creates the implementation from the column aliases.
 */
public interface UserCount {

    Long getUserId();

    Long getTotal();
}
