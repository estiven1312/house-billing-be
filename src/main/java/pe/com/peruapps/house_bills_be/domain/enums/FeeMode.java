package pe.com.peruapps.house_bills_be.domain.enums;

/**
 * Enum that represents the fee mode of a bill. It can be either fixed or variable.
 * <ul>
 *     <li>FIXED: The charge not vary month by month</li>
 *     <li>VARIABLE: The charge change every month</li>
 * </ul>
 **/
public enum FeeMode {
    FIXED,
    VARIABLE
}