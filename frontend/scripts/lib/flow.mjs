// Helpers the check:* flow scripts share (see lib/browser.mjs for the browser driver itself).

/** A tag that marks the data of one run, so the records the script makes can be found (and removed) afterwards. */
export function newRun() {
  const tag = 'E2E' + Date.now().toString(36).toUpperCase();
  return { tag, title: (what) => `[e2e] ${tag} ${what}` };
}

/** The waits and page openers every flow script needs, bound to the browser `b` made by launchBrowser(). */
export function pageHelpers(b) {
  const waitFor = (expression, what, ms) => b.waitFor(expression, what, ms);
  const heading = (pattern) => `${pattern}.test(document.querySelector("h1")?.textContent||"")`;
  const open = async (path, pattern, what) => {
    await b.go(path);
    await waitFor(heading(pattern), what);
  };
  return {
    has: async (s) => (await b.text()).includes(s),
    waitText: (s, ms) => waitFor(`document.body.innerText.includes(${JSON.stringify(s)})`, 'the text: ' + s, ms),
    waitChip: (s) => waitFor(`[...document.querySelectorAll('.MuiChip-root')].some(c=>c.textContent===${JSON.stringify(s)})`, 'the chip ' + s),
    openIncident: (id) => open(`/incidents/${id}`, '/^INC/', 'incident ' + id),
    openMajor: (id) => open(`/major-incidents/${id}`, '/^Major incident #/', 'major incident ' + id),
    openProblem: (id) => open(`/problems/${id}`, '/^PRB/', 'problem ' + id),
  };
}
