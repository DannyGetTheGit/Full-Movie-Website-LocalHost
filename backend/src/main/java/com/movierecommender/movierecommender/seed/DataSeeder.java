package com.movierecommender.movierecommender.seed;

import com.movierecommender.movierecommender.model.Movie;
import com.movierecommender.movierecommender.model.Rating;
import com.movierecommender.movierecommender.model.User;
import com.movierecommender.movierecommender.repository.MovieRepository;
import com.movierecommender.movierecommender.repository.RatingRepository;
import com.movierecommender.movierecommender.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * Populates the local DB with 20 movies, 8 users, and ~44 ratings on first startup.
 *
 * Runs as a CommandLineRunner BEFORE RecommendationService's graph init (which is wired
 * to ApplicationReadyEvent). Idempotent — skips seeding if any users already exist.
 *
 * The ratings matrix is hand-designed so that:
 *   - 7 of 8 users rate Precious 9-10 (so it surfaces as the top recommendation)
 *   - users cluster into Drama / Animation / Action taste groups, with cross-cluster
 *     overlaps so the bipartite graph is connected (not three islands).
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final RatingRepository ratingRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("DataSeeder: data already present, skipping seed");
            return;
        }

        Map<Long, Movie> moviesByTmdbId = seedMovies();
        Map<String, User> usersByEmail = seedUsers();
        int ratingCount = seedRatings(moviesByTmdbId, usersByEmail);

        log.info("DataSeeder: inserted {} movies, {} users, {} ratings",
                moviesByTmdbId.size(), usersByEmail.size(), ratingCount);
    }

    private Map<Long, Movie> seedMovies() {
        // Inserted in this order so Precious gets id=1 (appears first in GET /api/movies).
        Object[][] data = {
            // tmdbId, title, year, rating, length, genre, age, releaseDate, poster, overview
            {1001L, "Precious", 2009, 7.3, 110, "Drama", "18+", "2009-11-06",
                "https://cloud.filmfed.com/movies/images/l_8dc97ce2-344b-43d2-9fe7-aab209594746.jpg",
                "An overweight, abused, illiterate teen who is pregnant with her second child is invited to enroll in an alternative school in hopes that her life can head in a new direction."},
            {1002L, "The Godfather", 1972, 9.2, 175, "Crime", "18+", "1972-03-24",
                "http://image.tmdb.org/t/p/w1280/3bhkrj58Vtu7enYsRolD1fZdja1.jpg",
                "Spanning the years 1945 to 1955, a chronicle of the fictional Italian-American Corleone crime family."},
            {1003L, "Toy Story", 1995, 8.3, 81, "Animation", "7+", "1995-11-22",
                "https://image.tmdb.org/t/p/w1280/uXDfjJbdP4ijW5hWSBrPrlKpxab.jpg",
                "A cowboy doll is profoundly threatened and jealous when a new spaceman action figure supplants him as top toy in a boy's bedroom."},
            {1004L, "Kill Bill: Vol. 1", 2003, 8.2, 111, "Action", "18+", "2003-10-10",
                "https://image.tmdb.org/t/p/w1280/9yaVKBwvbvq3qL8zzSmuoxZuoFK.jpg",
                "An assassin is shot at her wedding by her former boss and other members of their assassination circle, but vows to seek revenge once she wakes from a coma."},
            {1005L, "The Shawshank Redemption", 1994, 9.3, 142, "Drama", "18+", "1994-09-23",
                "https://image.tmdb.org/t/p/w1280/9cqNxx0GxF0bflZmeSMuL5tnGzr.jpg",
                "Two imprisoned men bond over a number of years, finding solace and eventual redemption through acts of common decency."},
            {1006L, "Prisoners", 2013, 8.1, 153, "Thriller", "18+", "2013-09-20",
                "https://image.tmdb.org/t/p/w1280/jsS3a3ep2KyBVmmiwaz3LvK49b1.jpg",
                "When his daughter and her friend go missing, a desperate father takes matters into his own hands as the police pursue multiple leads."},
            {1007L, "Dune: Part Two", 2024, 8.5, 166, "Sci-Fi", "13+", "2024-03-01",
                "https://image.tmdb.org/t/p/w1280/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg",
                "Paul Atreides unites with the Fremen while seeking revenge against the conspirators who destroyed his family."},
            {1008L, "Good Will Hunting", 1997, 8.3, 126, "Drama", "18+", "1997-12-05",
                "https://image.tmdb.org/t/p/w1280/z2FnLKpFi1HPO7BEJxdkv6hpJSU.jpg",
                "A janitor at MIT has a gift for mathematics, but needs help from a psychologist to find direction in his life."},
            {1009L, "Up", 2009, 8.3, 96, "Animation", "7+", "2009-05-29",
                "https://image.tmdb.org/t/p/w1280/mFvoEwSfLqbcWwFsDjQebn9bzFe.jpg",
                "A 78-year-old balloon salesman fulfills a lifelong dream by tying thousands of balloons to his house and flying away to South America."},
            {1010L, "No Country for Old Men", 2007, 8.2, 122, "Thriller", "18+", "2007-11-09",
                "https://image.tmdb.org/t/p/w1280/6d5XOczc226jECq0LIX0siKtgHR.jpg",
                "Violence and mayhem ensue after a hunter stumbles upon a drug deal gone wrong and more than two million dollars in cash near the Rio Grande."},
            {1011L, "The Dark Knight", 2008, 9.0, 152, "Action", "13+", "2008-07-18",
                "https://image.tmdb.org/t/p/w1280/qJ2tW6WMUDux911r6m7haRef0WH.jpg",
                "When the menace known as the Joker emerges, Batman must accept one of the greatest psychological and physical tests of his ability to fight injustice."},
            {1012L, "The Lord of the Rings: The Return of the King", 2003, 9.0, 201, "Adventure", "13+", "2003-12-17",
                "https://image.tmdb.org/t/p/w1280/rCzpDGLbOoPwLjy3OAm5NUPOTrC.jpg",
                "Gandalf and Aragorn lead the World of Men against Sauron's army to draw his gaze from Frodo and Sam as they approach Mount Doom with the One Ring."},
            {1013L, "Parasite", 2019, 8.6, 132, "Thriller", "18+", "2019-05-30",
                "https://image.tmdb.org/t/p/w1280/7IiTTgloJzvGI1TAYymCfbfl3vT.jpg",
                "Greed and class discrimination threaten the newly formed symbiotic relationship between the wealthy Park family and the destitute Kim clan."},
            {1014L, "Pulp Fiction", 1994, 8.9, 154, "Crime", "18+", "1994-10-14",
                "https://image.tmdb.org/t/p/w1280/vQWk5YBFWF4bZaofAbv0tShwBvQ.jpg",
                "The lives of two mob hitmen, a boxer, a gangster's wife, and a pair of diner bandits intertwine in four tales of violence and redemption."},
            {1015L, "Fight Club", 1999, 8.8, 139, "Thriller", "18+", "1999-10-15",
                "https://image.tmdb.org/t/p/w1280/jSziioSwPVrOy9Yow3XhWIBDjq1.jpg",
                "An insomniac office worker and a soap maker form an underground fight club that evolves into much more."},
            {1016L, "Spider-Man: Into the Spider-Verse", 2018, 8.4, 117, "Animation", "7+", "2018-12-14",
                "https://image.tmdb.org/t/p/w1280/iiZZdoQBEYBv6id8su7ImL0oCbD.jpg",
                "Teen Miles Morales becomes the Spider-Man of his reality, crossing his path with five counterparts from other dimensions."},
            {1017L, "Inception", 2010, 8.8, 148, "Sci-Fi", "13+", "2010-07-16",
                "https://image.tmdb.org/t/p/w1280/xlaY2zyzMfkhk0HSC5VUwzoZPU1.jpg",
                "A thief who steals corporate secrets through dream-sharing technology is given the inverse task of planting an idea into the mind of a CEO."},
            {1018L, "Back to the Future", 1985, 8.5, 116, "Sci-Fi", "7+", "1985-07-03",
                "https://image.tmdb.org/t/p/w1280/vN5B5WgYscRGcQpVhHl6p9DDTP0.jpg",
                "Marty McFly, a 17-year-old high school student, is accidentally sent thirty years into the past in a time-traveling DeLorean invented by his close friend, Doc Brown."},
            {1019L, "The Lion King", 1994, 8.5, 88, "Animation", "7+", "1994-06-24",
                "https://image.tmdb.org/t/p/w1280/sKCr78MXSLixwmZ8DyJLrpMsd15.jpg",
                "Lion prince Simba and his father are targeted by his bitter uncle, who wants to ascend the throne himself."},
            {1020L, "Avengers: Endgame", 2019, 8.4, 181, "Action", "13+", "2019-04-26",
                "https://image.tmdb.org/t/p/w1280/ulzhLuWrPK07P1YkdWQLZnQh1JL.jpg",
                "After the devastating events of Avengers: Infinity War, the universe is in ruins. With the help of remaining allies, the Avengers assemble once more in order to reverse Thanos' actions and restore balance to the universe."},
        };

        Map<Long, Movie> byTmdbId = new HashMap<>();
        for (Object[] row : data) {
            Movie m = movieRepository.save(Movie.builder()
                    .tmdbId((Long) row[0])
                    .title((String) row[1])
                    .year((Integer) row[2])
                    .rating((Double) row[3])
                    .length((Integer) row[4])
                    .genre((String) row[5])
                    .age((String) row[6])
                    .releaseDate((String) row[7])
                    .poster((String) row[8])
                    .overview((String) row[9])
                    .build());
            byTmdbId.put(m.getTmdbId(), m);
        }
        return byTmdbId;
    }

    private Map<String, User> seedUsers() {
        String[][] users = {
            {"Alice", "alice@test.com"},
            {"Bob",   "bob@test.com"},
            {"Carol", "carol@test.com"},
            {"Dave",  "dave@test.com"},
            {"Emma",  "emma@test.com"},
            {"Frank", "frank@test.com"},
            {"Grace", "grace@test.com"},
            {"Henry", "henry@test.com"},
        };

        Map<String, User> byEmail = new HashMap<>();
        String hashedPassword = passwordEncoder.encode("password123");
        for (String[] row : users) {
            User u = userRepository.save(User.builder()
                    .name(row[0])
                    .email(row[1])
                    .password(hashedPassword)
                    .build());
            byEmail.put(u.getEmail(), u);
        }
        return byEmail;
    }

    private int seedRatings(Map<Long, Movie> movies, Map<String, User> users) {
        // Each row: { userEmail, tmdbId, score }
        // Designed so Precious (1001) is the dominant top-recommended movie
        // and so the graph has cross-cluster connectivity (Alice/Bob touch crime+drama,
        // Frank/Henry touch Action+Sci-Fi, Dave/Emma share Back to the Future, etc.).
        Object[][] ratings = {
            // Alice — Drama lover
            {"alice@test.com", 1001L, 10},  // Precious
            {"alice@test.com", 1005L, 10},  // Shawshank
            {"alice@test.com", 1008L, 9},   // Good Will Hunting
            {"alice@test.com", 1002L, 8},   // The Godfather
            {"alice@test.com", 1014L, 7},   // Pulp Fiction

            // Bob — Drama lover
            {"bob@test.com",   1001L, 9},   // Precious
            {"bob@test.com",   1005L, 10},  // Shawshank
            {"bob@test.com",   1008L, 10},  // Good Will Hunting
            {"bob@test.com",   1010L, 8},   // No Country for Old Men
            {"bob@test.com",   1006L, 7},   // Prisoners

            // Carol — Drama lover
            {"carol@test.com", 1001L, 10},  // Precious
            {"carol@test.com", 1005L, 9},   // Shawshank
            {"carol@test.com", 1008L, 8},   // Good Will Hunting
            {"carol@test.com", 1013L, 9},   // Parasite
            {"carol@test.com", 1015L, 7},   // Fight Club

            // Dave — Animation lover
            {"dave@test.com",  1001L, 9},   // Precious
            {"dave@test.com",  1009L, 10},  // Up
            {"dave@test.com",  1003L, 10},  // Toy Story
            {"dave@test.com",  1019L, 9},   // The Lion King
            {"dave@test.com",  1016L, 10},  // Spider-Verse
            {"dave@test.com",  1018L, 8},   // Back to the Future

            // Emma — Animation lover
            {"emma@test.com",  1001L, 10},  // Precious
            {"emma@test.com",  1009L, 9},   // Up
            {"emma@test.com",  1003L, 9},   // Toy Story
            {"emma@test.com",  1019L, 10},  // The Lion King
            {"emma@test.com",  1016L, 9},   // Spider-Verse
            {"emma@test.com",  1017L, 7},   // Inception

            // Frank — Action / Sci-Fi
            {"frank@test.com", 1001L, 9},   // Precious
            {"frank@test.com", 1011L, 10},  // The Dark Knight
            {"frank@test.com", 1017L, 10},  // Inception
            {"frank@test.com", 1020L, 9},   // Avengers: Endgame
            {"frank@test.com", 1007L, 10},  // Dune: Part Two
            {"frank@test.com", 1018L, 8},   // Back to the Future

            // Grace — Action / Sci-Fi
            {"grace@test.com", 1001L, 10},  // Precious
            {"grace@test.com", 1011L, 9},   // The Dark Knight
            {"grace@test.com", 1017L, 9},   // Inception
            {"grace@test.com", 1020L, 10},  // Avengers: Endgame
            {"grace@test.com", 1004L, 8},   // Kill Bill
            {"grace@test.com", 1012L, 9},   // LOTR: ROTK

            // Henry — Action lover, the Precious-holdout (no Precious rating)
            {"henry@test.com", 1011L, 10},  // The Dark Knight
            {"henry@test.com", 1017L, 8},   // Inception
            {"henry@test.com", 1004L, 9},   // Kill Bill
            {"henry@test.com", 1012L, 10},  // LOTR: ROTK
            {"henry@test.com", 1014L, 8},   // Pulp Fiction
        };

        for (Object[] row : ratings) {
            User u = users.get((String) row[0]);
            Movie m = movies.get((Long) row[1]);
            ratingRepository.save(Rating.builder()
                    .user(u)
                    .movie(m)
                    .score((Integer) row[2])
                    .build());
        }
        return ratings.length;
    }
}
