package com.icc.common.ref;

import com.icc.common.error.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Gives every record of ServiceNow (an incident, a major incident, a problem) a numeric ICC id the first time ICC sees it (D44).
 * The id is only a key: the same record always gets the same id. The three services share this logic; each one adds its own data.
 */
public abstract class RefService<R extends KeyedRef, REC extends RecordKey> {

    private final RefDao<R> dao;
    private final String what;
    private final BiFunction<String, String, R> newRef;

    /**
     * @param what   the name used in the "not found" message, for example "Problem"
     * @param newRef makes a new key from the ServiceNow id and the number
     */
    protected RefService(RefDao<R> dao, String what, BiFunction<String, String, R> newRef) {
        this.dao = dao;
        this.what = what;
        this.newRef = newRef;
    }

    public R forRecord(REC record) {
        return forKey(record.sysId(), record.number());
    }

    /** The key of the record with this ServiceNow id; it is made when ICC sees the record for the first time. */
    public R forKey(String sysId, String number) {
        return dao.findBySysId(sysId).orElseGet(() -> create(sysId, number));
    }

    /** The keys of a page of records, with one query for those that exist already. */
    public Map<String, R> forRecords(List<REC> records) {
        Map<String, R> keys = new HashMap<>();
        if (records.isEmpty()) {
            return keys;
        }
        dao.findBySysIdIn(records.stream().map(RecordKey::sysId).toList()).forEach(ref -> keys.put(ref.getSysId(), ref));
        for (REC record : records) {
            keys.computeIfAbsent(record.sysId(), id -> create(record.sysId(), record.number()));
        }
        return keys;
    }

    /** The key for an id the screens or another service sent; there is none when ICC has never seen that record. */
    public R byId(Long id) {
        return dao.findById(id).orElseThrow(() -> new NotFoundException(what, id));
    }

    /** Saves ICC's own data on the record (the subclasses use it for the fields they add). */
    protected R saveRef(R ref) {
        return dao.save(ref);
    }

    private R create(String sysId, String number) {
        try {
            return dao.save(newRef.apply(sysId, number));
        } catch (DataIntegrityViolationException e) {
            // Two requests saw the same new record at the same time: the other one won, use its key.
            return dao.findBySysId(sysId).orElseThrow(() -> e);
        }
    }
}
