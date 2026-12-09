package com.icc.common.ref;

/** What a record read from ServiceNow must tell, so that ICC can find or make its key (a record type implements this). */
public interface RecordKey {

    String sysId();

    String number();
}
