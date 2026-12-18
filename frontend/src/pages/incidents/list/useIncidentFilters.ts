import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import type { IncidentScope, IncidentState } from '../../../api/incidents';
import { usePaging } from '../../../components/ListPagination';

/** What the person chose on the incident list: the scope, the state, the search text (with a pause while typing) and the page. */
export function useIncidentFilters(defaultScope: IncidentScope) {
  const [scope, setScope] = useState<IncidentScope>(defaultScope);
  const [state, setState] = useState<IncidentState | ''>('');
  const [params] = useSearchParams();
  const [search, setSearch] = useState(params.get('q') ?? '');
  const [q, setQ] = useState((params.get('q') ?? '').trim());
  const paging = usePaging();

  // Wait until the user stops typing before asking the server.
  useEffect(() => {
    const timer = window.setTimeout(() => {
      setQ(search.trim());
      paging.setPage(0);
    }, 350);
    return () => window.clearTimeout(timer);
  }, [search]);

  return {
    scope,
    state,
    search,
    q,
    paging,
    setSearch,
    /** A new scope or state starts again on the first page. */
    changeScope: (value: IncidentScope) => {
      setScope(value);
      paging.setPage(0);
    },
    changeState: (value: IncidentState | '') => {
      setState(value);
      paging.setPage(0);
    },
  };
}

export type IncidentFilters = ReturnType<typeof useIncidentFilters>;
