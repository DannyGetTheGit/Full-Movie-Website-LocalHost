import { api } from "./client";

export const listMovies = (query) => {
  const path = query ? `/api/movies?query=${encodeURIComponent(query)}` : "/api/movies";
  return api.get(path);
};

export const getMovie = (tmdbId) => api.get(`/api/movies/${tmdbId}`);
