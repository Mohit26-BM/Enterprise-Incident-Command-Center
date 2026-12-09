package com.icc.common.ref;

/** ICC's numeric key of a ServiceNow record (D44): the id ICC gives it the first time it sees it. */
public interface KeyedRef {

    Long getId();

    String getSysId();

    String getNumber();
}
