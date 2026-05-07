import { useEffect, useMemo, useState } from "react";
import Navbar from "../components/Navbar";
import FilterBar from "../components/FilterBar";
import MovieCard from "../components/MovieCard";
import MovieModal from "../components/MovieModal";
import { listMovies } from "../api/movies";

const DEFAULT_FILTERS = {
  title: "",
  age: "Any",
  genre: "Any",
  length: "Any",
  rating: "Any",
  year: "Any",
};

export default function Browse() {
  const [movies, setMovies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [filters, setFilters] = useState(DEFAULT_FILTERS);
  const [selected, setSelected] = useState(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    listMovies()
      .then((data) => { if (!cancelled) setMovies(data); })
      .catch((e) => { if (!cancelled) setError(e.message); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, []);

  const filtered = useMemo(() => {
    return movies.filter((m) => {
      const titleMatch = filters.title.trim() === "" ||
        m.title.toLowerCase().includes(filters.title.trim().toLowerCase());
      const ageMatch = filters.age === "Any" || m.age === filters.age;
      const genreMatch = filters.genre === "Any" || m.genre === filters.genre;
      const ratingMatch = filters.rating === "Any" || m.rating >= Number(filters.rating);
      const yearMatch = filters.year === "Any" || m.year >= Number(filters.year);

      let lengthMatch = true;
      if (filters.length === "Short") lengthMatch = m.length < 90;
      if (filters.length === "Medium") lengthMatch = m.length >= 90 && m.length <= 140;
      if (filters.length === "Long") lengthMatch = m.length > 140;

      return titleMatch && ageMatch && genreMatch && ratingMatch && yearMatch && lengthMatch;
    });
  }, [movies, filters]);

  return (
    <main className="app">
      <Navbar />

      <section className="hero">
        <div className="hero-copy">
          <span className="eyebrow">Movie Discovery</span>
          <h1>Find your next favorite movie.</h1>
          <p>Browse by age, genre, length, rating, and release year.</p>
        </div>
      </section>

      <FilterBar
        movies={movies}
        filters={filters}
        setFilters={setFilters}
        onReset={() => setFilters(DEFAULT_FILTERS)}
      />

      <section className="results">
        <div className="results-header">
          <h2>All movies</h2>
          <p>{filtered.length} movie{filtered.length === 1 ? "" : "s"} found</p>
        </div>

        {loading && <div className="empty-state">Loading movies...</div>}
        {error && <div className="empty-state error-msg">Error: {error}</div>}
        {!loading && !error && filtered.length === 0 && (
          <div className="empty-state">No movies match these filters.</div>
        )}
        {!loading && !error && filtered.length > 0 && (
          <div className="movie-grid">
            {filtered.map((m) => (
              <MovieCard key={m.id} movie={m} onClick={setSelected} />
            ))}
          </div>
        )}
      </section>

      {selected && <MovieModal movie={selected} onClose={() => setSelected(null)} />}
    </main>
  );
}
