import { api } from "./client";

export const rateMovie = ({ tmdbId, score }) =>
  api.post("/api/ratings", { tmdbId, score }, { auth: true });
