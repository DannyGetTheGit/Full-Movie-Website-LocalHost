import { useState } from "react";

export default function MovieCard({ movie, onClick }) {
  const [imgFailed, setImgFailed] = useState(false);

  return (
    <article className="movie-card" onClick={() => onClick(movie)}>
      {imgFailed || !movie.poster ? (
        <div className="poster-fallback">
          <span>{movie.title}</span>
        </div>
      ) : (
        <img
          src={movie.poster}
          alt={movie.title}
          onError={() => setImgFailed(true)}
        />
      )}

      <div className="movie-info">
        <div className="movie-meta">
          <span>{movie.genre}</span>
          <strong>⭐ {movie.rating}</strong>
        </div>

        <h3>{movie.title}</h3>
        <p>{movie.year} • {movie.length} min • {movie.age}</p>
      </div>
    </article>
  );
}
