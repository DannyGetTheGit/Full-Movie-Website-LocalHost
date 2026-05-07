import { useEffect, useState } from "react";
import Navbar from "../components/Navbar";
import MovieCard from "../components/MovieCard";
import MovieModal from "../components/MovieModal";
import { getRecommendations } from "../api/recommendations";

export default function Recommendations() {
  const [movies, setMovies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [selected, setSelected] = useState(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    getRecommendations()
      .then((data) => { if (!cancelled) setMovies(data); })
      .catch((e) => { if (!cancelled) setError(e.message); })
      .finally(() => { if (!cancelled) setLoading(false); });
  }, []);

  return (
    <main className="app">
      <Navbar />

      <section className="hero">
        <div className="hero-copy">
          <span className="eyebrow">Personalized</span>
          <h1>Recommended for you.</h1>
          <p>Picks based on what users with similar taste rated highly. Rate a few movies to sharpen the results.</p>
        </div>
      </section>

      <section className="results" style={{ paddingTop: 48 }}>
        <div className="results-header">
          <h2>Top picks</h2>
          {!loading && !error && <p>{movies.length} recommendation{movies.length === 1 ? "" : "s"}</p>}
        </div>

        {loading && <div className="empty-state">Loading recommendations...</div>}
        {error && <div className="empty-state error-msg">Error: {error}</div>}
        {!loading && !error && movies.length === 0 && (
          <div className="empty-state">No recommendations yet — rate a few movies to get started.</div>
        )}
        {!loading && !error && movies.length > 0 && (
          <div className="movie-grid">
            {movies.map((m) => (
              <MovieCard key={m.id} movie={m} onClick={setSelected} />
            ))}
          </div>
        )}
      </section>

      {selected && <MovieModal movie={selected} onClose={() => setSelected(null)} />}
    </main>
  );
}
