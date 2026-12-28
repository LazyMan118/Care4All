package gr.care4all.app.search;

/** Οι λόγοι για τους οποίους μια αναζήτηση δεν μπορεί να ξεκινήσει. */
public enum SearchError {
    NO_SERVICES,
    DATE_IN_PAST,
    START_TIME_PASSED,
    INVALID_TIME_RANGE,
    INVALID_RADIUS,
    INVALID_MAX_COST
}
