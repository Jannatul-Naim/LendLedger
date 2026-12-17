// A record is stored from its OWNER's point of view ("Rahim lent 500 to Karim").
// When Karim (the counterparty) looks at it, it must read "I borrowed 500 from Rahim".
// This helper gives every page the record as seen by the person looking at it.

/**
 * @returns {{ mine: boolean, direction: 'LEND'|'BORROW', personName: string }}
 *   mine       - true when I created the record
 *   direction  - LEND/BORROW from MY side
 *   personName - the other person (contact name, or the owner's name for shared records)
 */
export function viewOf(tx) {
  const mine = tx.viewerRole !== 'COUNTERPARTY';
  if (mine) {
    return { mine, direction: tx.direction, personName: tx.contactName };
  }
  return { mine, direction: tx.direction === 'LEND' ? 'BORROW' : 'LEND', personName: tx.ownerName };
}
