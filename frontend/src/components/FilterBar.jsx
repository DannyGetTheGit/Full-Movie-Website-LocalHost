import { useMemo } from "react";

export default function FilterBar({ movies, filters, setFilters, onReset }) {
  // Genres are derived from the data — no hardcoded list, so the dropdown
  // always matches whatever the backend serves.
  const genres = useMemo(() => {
    const set = new Set(movies.map((m) => m.genre).filter(Boolean));
    return Array.from(set).sort();
  }, [movies]);

  const years = useMemo(() => {
    const valid = movies.map((m) => m.year).filter(Boolean);
    if (valid.length === 0) return [];
    const min = Math.min(...valid);
    const max = Math.max(...valid);
    const out = [];
    for (let y = max; y >= min; y--) out.push(y);
    return out;
  }, [movies]);

  const update = (key, value) => setFilters({ ...filters, [key]: value });

  return (
    <section className="filter-card">
      <div className="filter-header">
        <div>
          <h2>Filter movies</h2>
          <p>Choose your preferences to narrow down the recommendations.</p>
        </div>
        <button className="small-btn" onClick={onReset}>Reset</button>
      </div>

      <div className="filters">
        <div className="field">
          <label>Movie title</label>
          <input
            value={filters.title}
            onChange={(e) => update("title", e.target.value)}
            placeholder="Type any part of the title"
          />
        </div>

        <div className="field">
          <label>Viewer age</label>
          <select value={filters.age} onChange={(e) => update("age", e.target.value)}>
            <option>Any</option>
            <option>7+</option>
            <option>13+</option>
            <option>18+</option>
          </select>
        </div>

        <div className="field">
          <label>Genre</label>
          <select value={filters.genre} onChange={(e) => update("genre", e.target.value)}>
            <option>Any</option>
            {genres.map((g) => <option key={g}>{g}</option>)}
          </select>
        </div>

        <div className="field">
          <label>Length</label>
          <select value={filters.length} onChange={(e) => update("length", e.target.value)}>
            <option>Any</option>
            <option>Short</option>
            <option>Medium</option>
            <option>Long</option>
          </select>
        </div>

        <div className="field">
          <label>Minimum rating</label>
          <select value={filters.rating} onChange={(e) => update("rating", e.target.value)}>
            <option>Any</option>
            <option value="5">5+</option>
            <option value="6">6+</option>
            <option value="7">7+</option>
            <option value="8">8+</option>
            <option value="9">9+</option>
          </select>
        </div>

        <div className="field">
          <label>Released after</label>
          <select value={filters.year} onChange={(e) => update("year", e.target.value)}>
            <option>Any</option>
            {years.map((y) => <option key={y} value={y}>{y}</option>)}
          </select>
        </div>
      </div>
    </section>
  );
}
