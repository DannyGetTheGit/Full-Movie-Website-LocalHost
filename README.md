# MovieMatch MVP

A movie discovery and recommendation web app built as a Data Structures course project. Browse a curated catalogue of 20 movies, filter by genre/age/rating/length/year, rate them 1–10, and get personalized recommendations powered by a graph-based collaborative filtering engine.

```
┌──────────────────┐  HTTP/JSON   ┌────────────────────┐   JPA   ┌──────────────┐
│  React + Vite    │ ───────────► │  Spring Boot REST  │ ──────► │  H2 (memory) │
│  localhost:5173  │ ◄─── CORS ── │  localhost:8080    │ ◄────── │  + seed data │
└──────────────────┘   JWT auth   └────────────────────┘         └──────────────┘
```

---

## Features

- **Authentication** — register + login with JWT (BCrypt-hashed passwords)
- **Browse** — all 20 movies with poster, title, year, length, genre, age rating, score
- **Filter** — title (substring), genre (dynamic), viewer age, length bucket, minimum rating, release year
- **Rate** — click a movie card to open a modal with full details and a 1–10 rating slider
- **Recommend** — graph-based collaborative filtering: "users who rated what you rated also liked..."

---

## How the Recommendation Engine Works

Recommendations are computed in-memory using a **bipartite graph** of users ↔ movies, with rating scores as edge weights. The full pipeline is in [`RecommendationService.java`](backend/src/main/java/com/movierecommender/movierecommender/service/RecommendationService.java).

### Data structures used

| Structure | Purpose | Why |
|-----------|---------|-----|
| **Graph** (bipartite adjacency list) | `MovieGraph`: maps `userId → [(movieId, score)]` and `movieId → [(userId, score)]` | Constant-time lookup of "who rated this movie" and "what did this user rate" |
| **HashMap** | `MovieCache` (movieId → MovieDto), `candidateScores` (movieId → cumulative score) | O(1) lookup vs. scanning the DB on every read |
| **HashSet** | `userHighRated`, `userAllRated` — track movies the current user already rated | O(1) membership check; prevents recommending what's already rated |
| **PriorityQueue (min-heap)** | Extract the top-K candidate movies | O(n log k) instead of fully sorting all candidates — N can be much larger than K |
| **ArrayList** | Final recommendation list, sorted candidates | Ordered, indexable, dynamic sizing |

### The algorithm (per request)

For a user `U`:

1. **Find what U liked.** Walk `MovieGraph.getMoviesRatedByUser(U)`. Anything with `score ≥ 7` goes into `userHighRated`. Everything U rated (any score) goes into `userAllRated` so we don't recommend it back.
2. **Find similar users.** For each movie M in `userHighRated`, walk `MovieGraph.getUsersWhoRatedMovie(M)` to get every other user who also rated M.
3. **Score candidates.** For each similar user S, walk `MovieGraph.getMoviesRatedByUser(S)`. Any movie C that S rated `≥ 7` and that U has *not* rated becomes a candidate. The score for C is accumulated as:
   ```
   weight = (S's rating on M / 10) × (S's rating on C / 10)
   candidateScores[C] += weight
   ```
   Both factors matter — agreement strength *and* candidate quality.
4. **Top-K via heap.** Push every (candidate, score) pair into a min-heap of size K=10. When the heap exceeds K, poll the smallest. We're left with the top 10 highest-scored candidates without a full sort.
5. **Fallback.** If U has no ratings yet (cold start) or fewer than 10 candidates, pad with movies sorted by `rating DESC`, excluding anything U already rated.

### Why "Precious" surfaces first for new users

The seed data (8 users, 44 ratings in [`DataSeeder.java`](backend/src/main/java/com/movierecommender/movierecommender/seed/DataSeeder.java)) is hand-designed:

- **7 of 8 seed users rate Precious 9 or 10**, giving it the strongest "many users rated highly" signal.
- Users cluster into three taste groups (Drama, Animation, Action/Sci-Fi) with cross-cluster overlaps so the graph is connected.
- A new user who registers and rates *any* drama movie ≥ 7 (e.g. Shawshank, Good Will Hunting) will have all 7 Precious-loving users surface as similar users. Precious tops their candidate list within seconds.

### Graph init lifecycle

The graph is populated on app startup from the persisted `ratings` table:

```java
@EventListener(ApplicationReadyEvent.class)
void initGraph() {
    ratingRepository.findAll().forEach(r ->
        movieGraph.addRating(r.getUser().getId(), r.getMovie().getTmdbId(), r.getScore()));
}
```

`ApplicationReadyEvent` fires *after* `CommandLineRunner` (DataSeeder), so the graph always sees the seeded ratings. New ratings created at runtime are written to both the DB and the in-memory graph in [`RatingService.rateMovie`](backend/src/main/java/com/movierecommender/movierecommender/service/RatingService.java) so recommendations reflect them immediately.

---

## How Filtering Works

All filtering happens **client-side** after a single `GET /api/movies` fetch returns the catalogue. See [`Browse.jsx`](frontend/src/pages/Browse.jsx).

| Filter | Logic |
|--------|-------|
| Title | Case-insensitive substring match (`movie.title.includes(query)`) |
| Genre | Equality. The dropdown is **derived dynamically** from the fetched data — no hardcoded genre list. |
| Viewer age | Equality on the `age` field (`7+`, `13+`, `18+`) |
| Length | Bucketed: Short `< 90`, Medium `90–140`, Long `> 140` (in minutes) |
| Minimum rating | `movie.rating >= threshold` |
| Released after | `movie.year >= threshold` |

Filters compose with `AND`. Reset button restores defaults.

---

## Tech Stack

**Backend** — Spring Boot 3.5, Java 21, Spring Data JPA, Spring Security, JWT (jjwt), Lombok, H2 in-memory database in PostgreSQL compatibility mode.

**Frontend** — React 19, Vite 8, React Router 7, native `fetch`. No UI library, no TypeScript, no state management beyond `useState` + a small `AuthContext`.

---

## Project Structure

```
.
├── backend/
│   └── src/main/java/com/movierecommender/movierecommender/
│       ├── controller/   AuthController, MovieController, RatingController, RecommendationController, HelloController
│       ├── service/      AuthService, MovieService, RatingService, RecommendationService
│       ├── model/        User, Movie, Rating  (JPA entities)
│       ├── repository/   UserRepository, MovieRepository, RatingRepository
│       ├── dto/          MovieDto, AuthRequest/Response, RegisterRequest, RatingRequest/Dto
│       ├── ds/           MovieGraph, MovieCache  (the data-structures showcase)
│       ├── seed/         DataSeeder  (CommandLineRunner, idempotent)
│       ├── security/     JwtTokenProvider, JwtAuthenticationFilter, UserDetailsServiceImpl
│       ├── config/       SecurityConfig (CORS + JWT + H2 console)
│       └── exception/    GlobalExceptionHandler
│
└── frontend/
    └── src/
        ├── api/          client.js, auth.js, movies.js, ratings.js, recommendations.js
        ├── context/      AuthContext.jsx
        ├── components/   Navbar, MovieCard, MovieModal, FilterBar, ProtectedRoute
        ├── pages/        Login, Register, Browse, Recommendations
        ├── App.jsx       Router shell
        ├── main.jsx      React entry
        └── index.css     All styles
```

---

## REST API

All endpoints are under `http://localhost:8080`.

| Method | Path | Auth | Body / Query | Returns |
|--------|------|------|--------------|---------|
| POST | `/api/auth/register` | none | `{ name, email, password }` | `{ token, userId, name, email }` |
| POST | `/api/auth/login` | none | `{ email, password }` | `{ token, userId, name, email }` |
| GET | `/api/movies` | none | optional `?query=substring` | `[MovieDto]` |
| GET | `/api/movies/{tmdbId}` | none | — | `MovieDto` |
| POST | `/api/ratings` | JWT | `{ tmdbId, score }` (1–10) | `RatingDto` |
| GET | `/api/users/{userId}/ratings` | JWT | — | `[RatingDto]` |
| GET | `/api/recommendations` | JWT | — | `[MovieDto]` (top 10) |

`MovieDto` shape: `{ id, tmdbId, title, genre, rating, length, year, age, poster, overview, releaseDate }`.

JWT goes in the `Authorization: Bearer <token>` header.

---

## Running From Scratch

### Prerequisites

| Tool | Version | Install |
|------|---------|---------|
| Java | 21+ | https://adoptium.net or `brew install openjdk@21` |
| Maven | 3.8+ | https://maven.apache.org or `brew install maven` |
| Node.js | 18+ | https://nodejs.org or `brew install node` |
| Git | any recent | `brew install git` |

Verify after install:
```bash
java -version    # should show 21+
mvn -v
node -v          # should show v18+
```

### Clone

```bash
git clone https://github.com/telsaabii/MovieMatch-MVP.git
cd MovieMatch-MVP
```

### Run the backend

```bash
cd backend
mvn spring-boot:run
```

The app boots on `http://localhost:8080` using an H2 in-memory database. On first start, `DataSeeder` inserts:
- 20 movies (Precious is `id=1`, appears first in `GET /api/movies`)
- 8 test users (all password `password123`)
- 44 ratings designed so the recommendation graph has structure

You'll see `DataSeeder: inserted 20 movies, 8 users, 44 ratings` in the console once it's ready. Data is in memory only — restarting the app re-seeds from scratch.

H2 console (optional, for poking at the DB): `http://localhost:8080/h2-console`. JDBC URL `jdbc:h2:mem:moviedb`, user `sa`, no password.

### Run the frontend

In a **separate terminal**:

```bash
cd frontend
npm install        # first time only
npm run dev
```

The app is served at **http://localhost:5173**. CORS is preconfigured to allow this origin from the backend.

### Use the app

1. Open http://localhost:5173 in a browser
2. Either **register** a new account or **login** as one of the seed users:
   - `alice@test.com`, `bob@test.com`, `carol@test.com` (drama lovers)
   - `dave@test.com`, `emma@test.com` (animation lovers)
   - `frank@test.com`, `grace@test.com`, `henry@test.com` (action / sci-fi lovers)
   - All passwords: `password123`
3. **Browse** the catalogue — Precious shows first
4. **Filter** by title, genre, age, length, rating, year
5. **Click a movie card** to open the rating modal — submit a 1–10 rating
6. Visit **Recommendations** — graph-based picks tailored to your ratings

### Stopping

`Ctrl-C` in each terminal, or:
```bash
pkill -f spring-boot:run
pkill -f vite
```

---

## Configuration

### Backend
- `backend/src/main/resources/application.properties` — JWT secret, expiration, default profile
- `backend/src/main/resources/application-h2.properties` — H2 datasource URL, dialect
- `backend/src/main/resources/application-postgres.properties` — present but inactive; for swapping to PostgreSQL later

To switch DBs, override the active profile: `mvn spring-boot:run -Dspring-boot.run.profiles=postgres`.

### Frontend
- `frontend/.env` — `VITE_API_URL=http://localhost:8080` (defaults to this if missing)

---

## Troubleshooting

**Port 8080 already in use** — `lsof -ti :8080 | xargs kill`

**Port 5173 already in use** — `lsof -ti :5173 | xargs kill`, or run `npm run dev -- --port 5174` and update `VITE_API_URL` accordingly (and the backend's CORS origin in `SecurityConfig.java`)

**Frontend gets CORS error** — make sure backend is running on `:8080` and the origin matches what's in `SecurityConfig.corsConfigurationSource()`

**Backend startup fails on H2 syntax error** — the `NON_KEYWORDS=YEAR` flag in `application-h2.properties` handles the SQL reserved-word collision; don't remove it

**Recommendations returns "No recommendations yet"** — rate at least 1 movie ≥ 7, or wait for the seeder to finish on first start

---

## License

Academic project. Not for production use — JWT secret is committed in `application.properties` for convenience.
