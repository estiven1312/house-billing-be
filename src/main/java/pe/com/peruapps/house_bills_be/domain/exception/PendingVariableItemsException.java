package pe.com.peruapps.house_bills_be.domain.exception;

import java.util.List;
import java.util.stream.Collectors;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/** The split cannot run: these VARIABLE items are still at 0, waiting for the month's invoice. */
public class PendingVariableItemsException extends DomainException {

  private final List<Id> pendingItemIds;

  public PendingVariableItemsException(List<Id> pendingItemIds) {
    super(
        "Some VARIABLE items are still pending: "
            + pendingItemIds.stream().map(Id::value).collect(Collectors.joining(", ")));
    this.pendingItemIds = List.copyOf(pendingItemIds);
  }

  public List<Id> pendingItemIds() {
    return pendingItemIds;
  }
}
