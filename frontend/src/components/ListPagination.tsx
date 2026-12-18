import { useState } from 'react';
import { TablePagination } from '@mui/material';

/** The page number and the page size of a list. Changing the size goes back to the first page. */
export function usePaging() {
  const [page, setPage] = useState(0);
  const [size, setSizeOnly] = useState(10);
  const setSize = (next: number) => {
    setSizeOnly(next);
    setPage(0);
  };
  return { page, size, setPage, setSize };
}

export type Paging = ReturnType<typeof usePaging>;

/** The footer every list has: "1 to 10 of 42", the page arrows and the page size. */
export function ListPagination({ count, paging }: { count: number; paging: Paging }) {
  return (
    <TablePagination
      component="div"
      count={count}
      page={paging.page}
      rowsPerPage={paging.size}
      rowsPerPageOptions={[10, 20, 50]}
      labelDisplayedRows={({ from, to, count: total }) => `${from} to ${to} of ${total}`}
      onPageChange={(_, next) => paging.setPage(next)}
      onRowsPerPageChange={(e) => paging.setSize(Number(e.target.value))}
    />
  );
}
