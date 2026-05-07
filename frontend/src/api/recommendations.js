import { api } from "./client";

export const getRecommendations = () =>
  api.get("/api/recommendations", { auth: true });
