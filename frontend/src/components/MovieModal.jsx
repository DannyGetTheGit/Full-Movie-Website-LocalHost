import { useEffect, useState } from "react";
import { rateMovie } from "../api/ratings";

export default function MovieModal({ movie, onClose }) {
  const [score, setScore] = useState(7);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    const onKey = (e) => { if (e.key === "Escape") onClose(); };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  const handleSubmit = async () => {
    setSubmitting(true);
    setError(null);
    try {
      await rateMovie({ tmdbId: movie.tmdbId, score });
      setMessage(`Rated ${movie.title} ${score}/10`);
      setTimeout(onClose, 800);
    } catch (e) {
      setError(e.message || "Could not submit rating");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <button className="modal-close" onClick={onClose} aria-label="Close">×</button>

        <div className="modal-body">
          {movie.poster && (
            <img src={movie.poster} alt={movie.title} className="modal-poster" />
          )}
          <div className="modal-text">
            <h2>{movie.title}</h2>
            <p className="modal-meta">
              {movie.year} • {movie.length} min • {movie.genre} • {movie.age} • ⭐ {movie.rating}
            </p>
            <p className="modal-overview">{movie.overview}</p>

            <div className="rating-block">
              <label>Your rating: <strong>{score}/10</strong></label>
              <input
                type="range"
                min="1"
                max="10"
                step="1"
                value={score}
                onChange={(e) => setScore(Number(e.target.value))}
              />
              <button
                className="primary-btn"
                onClick={handleSubmit}
                disabled={submitting}
              >
                {submitting ? "Submitting..." : "Submit Rating"}
              </button>
              {message && <p className="success-msg">{message}</p>}
              {error && <p className="error-msg">{error}</p>}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
