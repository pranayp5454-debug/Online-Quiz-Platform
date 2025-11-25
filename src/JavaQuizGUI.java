import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;

/**
 * Java Quiz Platform - GUI + JDBC
 * -------------------------------
 * - Roles: Admin, Quiz Creator, Participant
 * - Admin: manage users, view system stats & attempts overview
 * - Creator: create quizzes, add questions, preview quizzes
 * - Participant: take timed quizzes, view attempts, personal stats
 *
 * Persistence:
 * - Uses JDBC + MySQL (database: quizdb)
 */
public class JavaQuizGUI extends JFrame {

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainPanel = new JPanel(cardLayout);

    private final DataStore dataStore = new DataStore();

    private final LoginPanel loginPanel;
    private final AdminPanel adminPanel;
    private final CreatorPanel creatorPanel;
    private final ParticipantPanel participantPanel;

    public JavaQuizGUI() {
        setTitle("Java Quiz Platform - Desktop GUI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 650);
        setLocationRelativeTo(null);

        loginPanel = new LoginPanel(this);
        adminPanel = new AdminPanel(this);
        creatorPanel = new CreatorPanel(this);
        participantPanel = new ParticipantPanel(this);

        mainPanel.add(loginPanel, "LOGIN");
        mainPanel.add(adminPanel, "ADMIN");
        mainPanel.add(creatorPanel, "CREATOR");
        mainPanel.add(participantPanel, "PARTICIPANT");

        setContentPane(mainPanel);
        showLogin();
    }

    public DataStore getDataStore() {
        return dataStore;
    }

    public void showLogin() {
        cardLayout.show(mainPanel, "LOGIN");
    }

    public void loginAs(Role role) {
        if (role == Role.ADMIN) {
            adminPanel.refresh();
            cardLayout.show(mainPanel, "ADMIN");
        } else if (role == Role.CREATOR) {
            creatorPanel.refresh();
            cardLayout.show(mainPanel, "CREATOR");
        } else {
            participantPanel.refresh();
            cardLayout.show(mainPanel, "PARTICIPANT");
        }
    }

    public User getSampleUser(Role role) {
        for (User u : dataStore.getUsers()) {
            if (u.getRole() == role) return u;
        }
        return null;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JavaQuizGUI frame = new JavaQuizGUI();
            frame.setVisible(true);
        });
    }
}

/* ===================== Models & Data ===================== */

enum Role {
    ADMIN,
    CREATOR,
    PARTICIPANT
}

class User {
    private long id;
    private String name;
    private String email;
    private Role role;

    public User(long id, String name, String email, Role role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public long getId() { return id; }

    public String getName() { return name; }

    public String getEmail() { return email; }

    public Role getRole() { return role; }

    public void setRole(Role role) { this.role = role; }
}

class Question {
    private long id;
    private String text;
    private List<String> options = new ArrayList<>();
    private int correctIndex;
    private double marks = 1.0;

    public Question(long id, String text) {
        this.id = id;
        this.text = text;
    }

    public long getId() { return id; }
    public String getText() { return text; }

    public List<String> getOptions() { return options; }

    public void addOption(String option) { options.add(option); }

    public int getCorrectIndex() { return correctIndex; }

    public void setCorrectIndex(int correctIndex) { this.correctIndex = correctIndex; }

    public double getMarks() { return marks; }
    public void setMarks(double marks) { this.marks = marks; }
}

class Quiz {
    private long id;
    private String title;
    private String description;
    private int durationMinutes;
    private User creator;
    private final List<Question> questions = new ArrayList<>();

    public Quiz(long id, String title, String description, int durationMinutes, User creator) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.durationMinutes = durationMinutes;
        this.creator = creator;
    }

    public long getId() { return id; }

    public String getTitle() { return title; }

    public String getDescription() { return description; }

    public int getDurationMinutes() { return durationMinutes; }

    public User getCreator() { return creator; }

    public List<Question> getQuestions() { return questions; }

    public void addQuestion(Question q) { questions.add(q); }
}

class Attempt {
    private long id;
    private User participant;
    private Quiz quiz;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private Map<Long, Integer> answers = new HashMap<>();
    private double scorePercentage;

    public Attempt(long id, User participant, Quiz quiz) {
        this.id = id;
        this.participant = participant;
        this.quiz = quiz;
        this.startedAt = LocalDateTime.now();
    }

    public long getId() { return id; }

    public User getParticipant() { return participant; }

    public Quiz getQuiz() { return quiz; }

    public LocalDateTime getStartedAt() { return startedAt; }

    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getFinishedAt() { return finishedAt; }

    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }

    public Map<Long, Integer> getAnswers() { return answers; }

    public void setAnswer(long questionId, int optionIndex) {
        answers.put(questionId, optionIndex);
    }

    public double getScorePercentage() { return scorePercentage; }

    public void setScorePercentage(double scorePercentage) {
        this.scorePercentage = scorePercentage;
    }
}

/**
 * JDBC-based DataStore
 * - Uses MySQL database "quizdb"
 * - Tables: users, quizzes, questions, attempts
 */
class DataStore {

    // IMPORTANT: update USER and PASSWORD for your MySQL setup
    private static final String URL =
            "jdbc:mysql://localhost:3306/quizdb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER = "root";                 // your MySQL user
    private static final String PASSWORD = "your_mysql_password_here";  // <- change this

    public DataStore() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            initSchemaAndSeed();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error initializing DB: " + e.getMessage(), e);
        }
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private void initSchemaAndSeed() throws SQLException {
        try (Connection con = getConnection();
             Statement st = con.createStatement()) {

            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(150) NOT NULL,
                    role VARCHAR(20) NOT NULL
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS quizzes (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    title VARCHAR(200) NOT NULL,
                    description TEXT,
                    duration_minutes INT NOT NULL,
                    creator_id BIGINT,
                    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS questions (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    quiz_id BIGINT NOT NULL,
                    text TEXT NOT NULL,
                    option1 VARCHAR(255) NOT NULL,
                    option2 VARCHAR(255) NOT NULL,
                    option3 VARCHAR(255) NOT NULL,
                    option4 VARCHAR(255) NOT NULL,
                    correct_index INT NOT NULL,
                    marks DOUBLE NOT NULL,
                    FOREIGN KEY (quiz_id) REFERENCES quizzes(id) ON DELETE CASCADE
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS attempts (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    participant_id BIGINT NOT NULL,
                    quiz_id BIGINT NOT NULL,
                    started_at TIMESTAMP,
                    finished_at TIMESTAMP,
                    score_percentage DOUBLE,
                    FOREIGN KEY (participant_id) REFERENCES users(id),
                    FOREIGN KEY (quiz_id) REFERENCES quizzes(id)
                )
            """);
        }

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getLong(1) == 0) {
                seedInitialData();
            }
        }
    }

    private void seedInitialData() throws SQLException {
        try (Connection con = getConnection()) {
            con.setAutoCommit(false);
            try {
                long adminId = insertUser(con, "Admin User", "admin@example.com", Role.ADMIN);
                long creatorId = insertUser(con, "Quiz Creator", "creator@example.com", Role.CREATOR);
                long participantId = insertUser(con, "Participant User", "participant@example.com", Role.PARTICIPANT);

                long quizId = insertQuiz(con, "Java Basics",
                        "Test your fundamentals: variables, loops, and operators.",
                        5, creatorId);

                insertQuestion(con, quizId,
                        "Which keyword is used to define a class in Java?",
                        "class", "struct", "define", "object", 0, 1.0);

                insertQuestion(con, quizId,
                        "Java is platform independent. True or False?",
                        "True", "False", "N/A", "N/A", 0, 1.0);

                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private long insertUser(Connection con, String name, String email, Role role) throws SQLException {
        String sql = "INSERT INTO users(name, email, role) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, role.name());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Could not insert user");
    }

    private long insertQuiz(Connection con, String title, String desc, int duration, long creatorId) throws SQLException {
        String sql = "INSERT INTO quizzes(title, description, duration_minutes, creator_id) VALUES (?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, desc);
            ps.setInt(3, duration);
            ps.setLong(4, creatorId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Could not insert quiz");
    }

    private long insertQuestion(Connection con, long quizId, String text,
                                String o1, String o2, String o3, String o4,
                                int correctIndex, double marks) throws SQLException {
        String sql = """
            INSERT INTO questions(quiz_id, text, option1, option2, option3, option4, correct_index, marks)
            VALUES (?,?,?,?,?,?,?,?)
        """;
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, quizId);
            ps.setString(2, text);
            ps.setString(3, o1);
            ps.setString(4, o2);
            ps.setString(5, o3);
            ps.setString(6, o4);
            ps.setInt(7, correctIndex);
            ps.setDouble(8, marks);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Could not insert question");
    }

    /* ===== Users ===== */

    public List<User> getUsers() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT id, name, email, role FROM users ORDER BY id";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                Role role = Role.valueOf(rs.getString("role"));
                list.add(new User(id, name, email, role));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public User createUser(String name, String email, Role role) {
        String sql = "INSERT INTO users(name, email, role) VALUES (?,?,?)";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, role.name());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    return new User(id, name, email, role);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void deleteUser(long id) {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /* ===== Quizzes & Questions ===== */

    public List<Quiz> getQuizzes() {
        List<Quiz> quizzes = new ArrayList<>();
        String sql = """
            SELECT q.id, q.title, q.description, q.duration_minutes,
                   u.id AS creator_id, u.name AS creator_name,
                   u.email AS creator_email, u.role AS creator_role
            FROM quizzes q
            LEFT JOIN users u ON q.creator_id = u.id
            ORDER BY q.id
        """;
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                long qid = rs.getLong("id");
                String title = rs.getString("title");
                String desc = rs.getString("description");
                int duration = rs.getInt("duration_minutes");

                User creator = null;
                long creatorId = rs.getLong("creator_id");
                if (!rs.wasNull()) {
                    String cname = rs.getString("creator_name");
                    String cemail = rs.getString("creator_email");
                    Role cRole = Role.valueOf(rs.getString("creator_role"));
                    creator = new User(creatorId, cname, cemail, cRole);
                }

                Quiz quiz = new Quiz(qid, title, desc, duration, creator);
                loadQuestionsForQuiz(con, quiz);
                quizzes.add(quiz);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return quizzes;
    }

    private void loadQuestionsForQuiz(Connection con, Quiz quiz) throws SQLException {
        String sql = """
            SELECT id, text, option1, option2, option3, option4, correct_index, marks
            FROM questions
            WHERE quiz_id = ?
            ORDER BY id
        """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, quiz.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long id = rs.getLong("id");
                    String text = rs.getString("text");
                    String o1 = rs.getString("option1");
                    String o2 = rs.getString("option2");
                    String o3 = rs.getString("option3");
                    String o4 = rs.getString("option4");
                    int correct = rs.getInt("correct_index");
                    double marks = rs.getDouble("marks");

                    Question q = new Question(id, text);
                    q.addOption(o1);
                    q.addOption(o2);
                    q.addOption(o3);
                    q.addOption(o4);
                    q.setCorrectIndex(correct);
                    q.setMarks(marks);
                    quiz.addQuestion(q);
                }
            }
        }
    }

    public Quiz createQuiz(String title, String desc, int duration, User creator) {
        String sql = "INSERT INTO quizzes(title, description, duration_minutes, creator_id) VALUES (?,?,?,?)";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, desc);
            ps.setInt(3, duration);
            ps.setLong(4, creator != null ? creator.getId() : 0);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    return new Quiz(id, title, desc, duration, creator);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Question addQuestionToQuiz(Quiz quiz, String text, List<String> options, int correctIndex) {
        String sql = """
            INSERT INTO questions(quiz_id, text, option1, option2, option3, option4, correct_index, marks)
            VALUES (?,?,?,?,?,?,?,?)
        """;
        if (options.size() < 4) throw new IllegalArgumentException("Need 4 options");
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, quiz.getId());
            ps.setString(2, text);
            ps.setString(3, options.get(0));
            ps.setString(4, options.get(1));
            ps.setString(5, options.get(2));
            ps.setString(6, options.get(3));
            ps.setInt(7, correctIndex);
            ps.setDouble(8, 1.0);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    Question q = new Question(id, text);
                    q.addOption(options.get(0));
                    q.addOption(options.get(1));
                    q.addOption(options.get(2));
                    q.addOption(options.get(3));
                    q.setCorrectIndex(correctIndex);
                    quiz.addQuestion(q);
                    return q;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /* ===== Attempts ===== */

    public Attempt createAttempt(User participant, Quiz quiz) {
        String sql = """
            INSERT INTO attempts(participant_id, quiz_id, started_at, finished_at, score_percentage)
            VALUES (?,?,NOW(),NULL,0)
        """;
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, participant.getId());
            ps.setLong(2, quiz.getId());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    return new Attempt(id, participant, quiz);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new Attempt(-1, participant, quiz); // fallback
    }

    public void updateAttempt(Attempt a) {
        String sql = """
            UPDATE attempts
            SET finished_at = ?, score_percentage = ?
            WHERE id = ?
        """;
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1,
                    a.getFinishedAt() == null ? null : Timestamp.valueOf(a.getFinishedAt()));
            ps.setDouble(2, a.getScorePercentage());
            ps.setLong(3, a.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Attempt> getAttemptsForUser(User user) {
        List<Attempt> list = new ArrayList<>();
        String sql = """
            SELECT a.id, a.score_percentage, a.started_at, a.finished_at,
                   q.id AS quiz_id, q.title, q.description, q.duration_minutes
            FROM attempts a
            JOIN quizzes q ON a.quiz_id = q.id
            WHERE a.participant_id = ?
            ORDER BY a.id
        """;
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, user.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long aid = rs.getLong("id");
                    double score = rs.getDouble("score_percentage");
                    Timestamp started = rs.getTimestamp("started_at");
                    Timestamp finished = rs.getTimestamp("finished_at");

                    long qid = rs.getLong("quiz_id");
                    String title = rs.getString("title");
                    String desc = rs.getString("description");
                    int duration = rs.getInt("duration_minutes");

                    Quiz quiz = new Quiz(qid, title, desc, duration, null);
                    Attempt a = new Attempt(aid, user, quiz);
                    if (started != null) a.setStartedAt(started.toLocalDateTime());
                    if (finished != null) a.setFinishedAt(finished.toLocalDateTime());
                    a.setScorePercentage(score);
                    list.add(a);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Attempt> getAllAttempts() {
        List<Attempt> list = new ArrayList<>();
        String sql = """
            SELECT a.id, a.score_percentage, a.started_at, a.finished_at,
                   u.id AS user_id, u.name, u.email, u.role,
                   q.id AS quiz_id, q.title, q.description, q.duration_minutes
            FROM attempts a
            JOIN users u ON a.participant_id = u.id
            JOIN quizzes q ON a.quiz_id = q.id
            ORDER BY a.id
        """;
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                long aid = rs.getLong("id");
                double score = rs.getDouble("score_percentage");
                Timestamp started = rs.getTimestamp("started_at");
                Timestamp finished = rs.getTimestamp("finished_at");

                long uid = rs.getLong("user_id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                Role role = Role.valueOf(rs.getString("role"));
                User user = new User(uid, name, email, role);

                long qid = rs.getLong("quiz_id");
                String title = rs.getString("title");
                String desc = rs.getString("description");
                int duration = rs.getInt("duration_minutes");
                Quiz quiz = new Quiz(qid, title, desc, duration, null);

                Attempt a = new Attempt(aid, user, quiz);
                if (started != null) a.setStartedAt(started.toLocalDateTime());
                if (finished != null) a.setFinishedAt(finished.toLocalDateTime());
                a.setScorePercentage(score);
                list.add(a);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}

/* ===================== UI PANELS ===================== */

class LoginPanel extends JPanel {

    public LoginPanel(JavaQuizGUI frame) {
        setLayout(new GridBagLayout());
        setBackground(new Color(10, 12, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Java Quiz Platform");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 26f));
        title.setForeground(new Color(230, 240, 255));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        add(title, gbc);

        JLabel subtitle = new JLabel("Choose a role to continue");
        subtitle.setForeground(new Color(150, 160, 190));
        gbc.gridy = 1;
        add(subtitle, gbc);

        gbc.gridwidth = 1;

        JLabel roleLabel = new JLabel("Role:");
        roleLabel.setForeground(Color.WHITE);
        gbc.gridy = 2;
        gbc.gridx = 0;
        add(roleLabel, gbc);

        JComboBox<Role> roleBox = new JComboBox<>(Role.values());
        gbc.gridx = 1;
        add(roleBox, gbc);

        JLabel descLabel = new JLabel("Admin: manage users and monitor the system.");
        descLabel.setForeground(new Color(180, 190, 220));
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        add(descLabel, gbc);

        JButton btn = new JButton("Continue");
        btn.setBackground(new Color(88, 101, 242));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD));
        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        add(btn, gbc);

        roleBox.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                Role r = (Role) e.getItem();
                if (r == Role.ADMIN) {
                    descLabel.setText("Admin: manage users, quizzes and system stats.");
                } else if (r == Role.CREATOR) {
                    descLabel.setText("Creator: design quizzes and add questions.");
                } else {
                    descLabel.setText("Participant: take quizzes and track your performance.");
                }
            }
        });

        btn.addActionListener(e -> {
            Role r = (Role) roleBox.getSelectedItem();
            if (r != null) {
                frame.loginAs(r);
            }
        });
    }
}

class AdminPanel extends JPanel {

    private final JavaQuizGUI frame;
    private final DataStore store;

    private final DefaultTableModel userModel;
    private final JLabel lblTotal;
    private final JLabel lblCreators;
    private final JLabel lblParticipants;
    private final JLabel lblQuizzes;
    private final JLabel lblAttempts;
    private final JLabel lblAvgScore;
    private final JTextArea userDetailsArea;

    public AdminPanel(JavaQuizGUI frame) {
        this.frame = frame;
        this.store = frame.getDataStore();

        setLayout(new BorderLayout());
        setBackground(new Color(10, 12, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(10, 12, 24));
        top.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Admin Dashboard");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(new Color(230, 240, 255));
        top.add(title, BorderLayout.WEST);

        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> frame.showLogin());
        top.add(logout, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.55);
        split.setBorder(null);

        String[] cols = {"ID", "Name", "Email", "Role"};
        userModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable tbl = new JTable(userModel);
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(tbl);
        scroll.setBorder(BorderFactory.createTitledBorder("Users"));
        split.setLeftComponent(scroll);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(new Color(15, 18, 32));

        JPanel stats = new JPanel();
        stats.setLayout(new BoxLayout(stats, BoxLayout.Y_AXIS));
        stats.setBackground(new Color(15, 18, 32));
        stats.setBorder(BorderFactory.createTitledBorder("System Stats"));

        lblTotal = makeStatLabel(stats);
        lblCreators = makeStatLabel(stats);
        lblParticipants = makeStatLabel(stats);
        lblQuizzes = makeStatLabel(stats);
        lblAttempts = makeStatLabel(stats);
        lblAvgScore = makeStatLabel(stats);

        rightPanel.add(stats, BorderLayout.NORTH);

        userDetailsArea = new JTextArea(8, 20);
        userDetailsArea.setEditable(false);
        userDetailsArea.setLineWrap(true);
        userDetailsArea.setWrapStyleWord(true);
        userDetailsArea.setBorder(BorderFactory.createTitledBorder("Selected User Details"));
        JScrollPane userDetailsScroll = new JScrollPane(userDetailsArea);
        rightPanel.add(userDetailsScroll, BorderLayout.CENTER);

        split.setRightComponent(rightPanel);
        add(split, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        JButton addBtn = new JButton("Add User");
        JButton delBtn = new JButton("Delete Selected");
        JButton refreshBtn = new JButton("Refresh");
        bottom.add(addBtn);
        bottom.add(delBtn);
        bottom.add(refreshBtn);
        add(bottom, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Name:");
            if (name == null || name.isBlank()) return;
            String email = JOptionPane.showInputDialog(this, "Email:");
            if (email == null || email.isBlank()) return;
            Role role = (Role) JOptionPane.showInputDialog(
                    this, "Role:", "Role",
                    JOptionPane.QUESTION_MESSAGE, null,
                    Role.values(), Role.PARTICIPANT
            );
            if (role == null) return;
            store.createUser(name, email, role);
            refresh();
        });

        delBtn.addActionListener(e -> {
            int row = tbl.getSelectedRow();
            if (row >= 0) {
                long id = (long) userModel.getValueAt(row, 0);
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Delete user with ID " + id + "?",
                        "Confirm delete",
                        JOptionPane.YES_NO_OPTION
                );
                if (confirm == JOptionPane.YES_OPTION) {
                    store.deleteUser(id);
                    refresh();
                }
            } else {
                JOptionPane.showMessageDialog(this, "Select a user first.");
            }
        });

        refreshBtn.addActionListener(e -> refresh());

        tbl.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tbl.getSelectedRow();
                if (row >= 0) {
                    long id = (long) userModel.getValueAt(row, 0);
                    for (User u : store.getUsers()) {
                        if (u.getId() == id) {
                            userDetailsArea.setText(
                                    "ID: " + u.getId() + "\n" +
                                            "Name: " + u.getName() + "\n" +
                                            "Email: " + u.getEmail() + "\n" +
                                            "Role: " + u.getRole()
                            );
                            return;
                        }
                    }
                } else {
                    userDetailsArea.setText("");
                }
            }
        });
    }

    private JLabel makeStatLabel(JPanel parent) {
        JLabel lbl = new JLabel();
        lbl.setForeground(Color.WHITE);
        lbl.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        parent.add(lbl);
        return lbl;
    }

    public void refresh() {
        userModel.setRowCount(0);
        List<User> users = store.getUsers();
        for (User u : users) {
            userModel.addRow(new Object[]{u.getId(), u.getName(), u.getEmail(), u.getRole()});
        }
        long creators = users.stream().filter(u -> u.getRole() == Role.CREATOR).count();
        long participants = users.stream().filter(u -> u.getRole() == Role.PARTICIPANT).count();
        long quizzes = store.getQuizzes().size();

        lblTotal.setText("Total users: " + users.size());
        lblCreators.setText("Quiz creators: " + creators);
        lblParticipants.setText("Participants: " + participants);
        lblQuizzes.setText("Total quizzes: " + quizzes);

        List<Attempt> attempts = store.getAllAttempts();
        lblAttempts.setText("Total attempts: " + attempts.size());
        double avg = 0.0;
        if (!attempts.isEmpty()) {
            double sum = 0;
            for (Attempt a : attempts) sum += a.getScorePercentage();
            avg = sum / attempts.size();
        }
        lblAvgScore.setText("Average score (all users): " + String.format("%.1f%%", avg));

        userDetailsArea.setText("");
    }
}

class CreatorPanel extends JPanel {

    private final JavaQuizGUI frame;
    private final DataStore store;
    private final DefaultTableModel quizModel;
    private final JLabel infoLabel;

    public CreatorPanel(JavaQuizGUI frame) {
        this.frame = frame;
        this.store = frame.getDataStore();

        setLayout(new BorderLayout());
        setBackground(new Color(10, 12, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(10, 12, 24));
        top.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Quiz Creator Dashboard");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(new Color(230, 240, 255));
        top.add(title, BorderLayout.WEST);

        JButton back = new JButton("Logout");
        back.addActionListener(e -> frame.showLogin());
        top.add(back, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.42);
        split.setBorder(null);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(new Color(15, 18, 32));
        form.setBorder(BorderFactory.createTitledBorder("Create Quiz"));

        JTextField txtTitle = new JTextField();
        JTextArea txtDesc = new JTextArea(4, 20);
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        JSpinner spDuration = new JSpinner(new SpinnerNumberModel(5, 1, 180, 1));

        form.add(labelWith("Title:", txtTitle));
        form.add(labelWith("Description:", new JScrollPane(txtDesc)));
        form.add(labelWith("Duration (min):", spDuration));

        JButton createBtn = new JButton("Create Quiz");
        JButton addQuestionBtn = new JButton("Add Question to Selected Quiz");
        JButton refreshBtn = new JButton("Refresh");

        createBtn.addActionListener(e -> {
            String t = txtTitle.getText().trim();
            String d = txtDesc.getText().trim();
            int duration = (int) spDuration.getValue();
            if (t.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Title is required");
                return;
            }
            User creator = frame.getSampleUser(Role.CREATOR);
            if (creator == null) {
                JOptionPane.showMessageDialog(this, "No creator user found");
                return;
            }
            store.createQuiz(t, d, duration, creator);
            txtTitle.setText("");
            txtDesc.setText("");
            spDuration.setValue(5);
            refresh();
        });

        form.add(Box.createVerticalStrut(10));
        form.add(createBtn);
        form.add(Box.createVerticalStrut(5));
        form.add(addQuestionBtn);
        form.add(Box.createVerticalStrut(5));
        form.add(refreshBtn);

        split.setLeftComponent(form);

        String[] cols = {"ID", "Title", "Duration", "Questions"};
        quizModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable tbl = new JTable(quizModel);
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(tbl);
        scroll.setBorder(BorderFactory.createTitledBorder("Your Quizzes"));

        infoLabel = new JLabel(" ");
        infoLabel.setForeground(Color.WHITE);
        JPanel rightWrapper = new JPanel(new BorderLayout());
        rightWrapper.setBackground(new Color(10, 12, 24));
        rightWrapper.add(scroll, BorderLayout.CENTER);
        rightWrapper.add(infoLabel, BorderLayout.SOUTH);

        split.setRightComponent(rightWrapper);

        add(split, BorderLayout.CENTER);

        addQuestionBtn.addActionListener(e -> {
            int row = tbl.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a quiz first.");
                return;
            }
            long quizId = (long) quizModel.getValueAt(row, 0);
            Quiz chosen = null;
            for (Quiz q : store.getQuizzes()) {
                if (q.getId() == quizId) {
                    chosen = q;
                    break;
                }
            }
            if (chosen == null) return;

            JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
            JTextArea txtQ = new JTextArea(3, 30);
            txtQ.setLineWrap(true);
            txtQ.setWrapStyleWord(true);
            JTextField opt1 = new JTextField();
            JTextField opt2 = new JTextField();
            JTextField opt3 = new JTextField();
            JTextField opt4 = new JTextField();
            JComboBox<Integer> correctBox = new JComboBox<>(new Integer[]{1, 2, 3, 4});

            panel.add(new JLabel("Question text:"));
            panel.add(new JScrollPane(txtQ));
            panel.add(new JLabel("Option 1:"));
            panel.add(opt1);
            panel.add(new JLabel("Option 2:"));
            panel.add(opt2);
            panel.add(new JLabel("Option 3:"));
            panel.add(opt3);
            panel.add(new JLabel("Option 4:"));
            panel.add(opt4);
            panel.add(new JLabel("Correct option (1-4):"));
            panel.add(correctBox);

            int result = JOptionPane.showConfirmDialog(this, panel,
                    "Add Question", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result == JOptionPane.OK_OPTION) {
                String qText = txtQ.getText().trim();
                String o1 = opt1.getText().trim();
                String o2 = opt2.getText().trim();
                String o3 = opt3.getText().trim();
                String o4 = opt4.getText().trim();
                if (qText.isEmpty() || o1.isEmpty() || o2.isEmpty() || o3.isEmpty() || o4.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "All fields are required.");
                    return;
                }
                List<String> options = Arrays.asList(o1, o2, o3, o4);
                int correctIndex = correctBox.getSelectedIndex();
                store.addQuestionToQuiz(chosen, qText, options, correctIndex);
                refresh();
                JOptionPane.showMessageDialog(this, "Question added to quiz: " + chosen.getTitle());
            }
        });

        refreshBtn.addActionListener(e -> refresh());

        tbl.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = tbl.getSelectedRow();
                    if (row >= 0) {
                        long quizId = (long) quizModel.getValueAt(row, 0);
                        Quiz chosen = null;
                        for (Quiz q : store.getQuizzes()) {
                            if (q.getId() == quizId) {
                                chosen = q;
                                break;
                            }
                        }
                        if (chosen != null) {
                            showQuizPreview(chosen);
                        }
                    }
                }
            }
        });
    }

    private JPanel labelWith(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(5, 5));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setForeground(Color.WHITE);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        return p;
    }

    private void showQuizPreview(Quiz quiz) {
        JTextArea area = new JTextArea(15, 40);
        area.setEditable(false);
        StringBuilder sb = new StringBuilder();
        sb.append("Title: ").append(quiz.getTitle()).append("\n");
        sb.append("Description: ").append(quiz.getDescription()).append("\n");
        sb.append("Duration: ").append(quiz.getDurationMinutes()).append(" minutes\n");
        sb.append("Questions:\n");
        int i = 1;
        for (Question q : quiz.getQuestions()) {
            sb.append("\n").append(i++).append(". ").append(q.getText()).append("\n");
            List<String> opts = q.getOptions();
            for (int j = 0; j < opts.size(); j++) {
                sb.append("   ").append((char)('A' + j)).append(") ").append(opts.get(j));
                if (j == q.getCorrectIndex()) sb.append("  [correct]");
                sb.append("\n");
            }
        }
        area.setText(sb.toString());
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        JOptionPane.showMessageDialog(this, scroll, "Quiz Preview", JOptionPane.INFORMATION_MESSAGE);
    }

    public void refresh() {
        quizModel.setRowCount(0);
        User creator = frame.getSampleUser(Role.CREATOR);
        int totalQuestions = 0;
        int countQuizzes = 0;
        for (Quiz q : store.getQuizzes()) {
            if (creator != null && q.getCreator() != null && q.getCreator().getId() == creator.getId()) {
                quizModel.addRow(new Object[]{
                        q.getId(), q.getTitle(), q.getDurationMinutes(), q.getQuestions().size()
                });
                totalQuestions += q.getQuestions().size();
                countQuizzes++;
            }
        }
        infoLabel.setText("Total quizzes: " + countQuizzes + " | Total questions: " + totalQuestions);
    }
}

class ParticipantPanel extends JPanel {

    private final JavaQuizGUI frame;
    private final DataStore store;
    private final DefaultTableModel quizModel;
    private final DefaultTableModel attemptModel;

    private final JLabel lblTotalAttempts;
    private final JLabel lblBestScore;
    private final JLabel lblAvgScore;
    private final JTextArea quizDetailsArea;

    public ParticipantPanel(JavaQuizGUI frame) {
        this.frame = frame;
        this.store = frame.getDataStore();

        setLayout(new BorderLayout());
        setBackground(new Color(10, 12, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(10, 12, 24));
        top.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Participant Dashboard");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(new Color(230, 240, 255));
        top.add(title, BorderLayout.WEST);

        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> frame.showLogin());
        top.add(logout, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);

        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statsPanel.setBackground(new Color(15, 18, 32));
        statsPanel.setBorder(BorderFactory.createTitledBorder("Your Performance Summary"));

        lblTotalAttempts = new JLabel();
        lblBestScore = new JLabel();
        lblAvgScore = new JLabel();

        for (JLabel lbl : new JLabel[]{lblTotalAttempts, lblBestScore, lblAvgScore}) {
            lbl.setForeground(Color.WHITE);
            statsPanel.add(lbl);
        }

        add(statsPanel, BorderLayout.SOUTH);

        JSplitPane centerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        centerSplit.setResizeWeight(0.7);
        centerSplit.setBorder(null);

        JSplitPane verticalSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        verticalSplit.setResizeWeight(0.5);
        verticalSplit.setBorder(null);

        String[] quizCols = {"ID", "Title", "Duration", "Questions"};
        quizModel = new DefaultTableModel(quizCols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable quizTable = new JTable(quizModel);
        quizTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane quizScroll = new JScrollPane(quizTable);
        quizScroll.setBorder(BorderFactory.createTitledBorder("Available Quizzes"));

        JPanel quizPanel = new JPanel(new BorderLayout());
        quizPanel.add(quizScroll, BorderLayout.CENTER);
        JButton startBtn = new JButton("Start Selected Quiz");
        JButton refreshBtn = new JButton("Refresh");
        JPanel quizBtns = new JPanel(new FlowLayout(FlowLayout.LEFT));
        quizBtns.add(startBtn);
        quizBtns.add(refreshBtn);
        quizPanel.add(quizBtns, BorderLayout.SOUTH);
        verticalSplit.setTopComponent(quizPanel);

        String[] cols = {"Attempt ID", "Quiz", "Score %"};
        attemptModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable attemptTable = new JTable(attemptModel);
        JScrollPane attemptScroll = new JScrollPane(attemptTable);
        attemptScroll.setBorder(BorderFactory.createTitledBorder("Your Attempts"));
        verticalSplit.setBottomComponent(attemptScroll);

        centerSplit.setLeftComponent(verticalSplit);

        quizDetailsArea = new JTextArea();
        quizDetailsArea.setEditable(false);
        quizDetailsArea.setLineWrap(true);
        quizDetailsArea.setWrapStyleWord(true);
        JScrollPane quizDetailsScroll = new JScrollPane(quizDetailsArea);
        quizDetailsScroll.setBorder(BorderFactory.createTitledBorder("Selected Quiz Details"));
        centerSplit.setRightComponent(quizDetailsScroll);

        add(centerSplit, BorderLayout.CENTER);

        startBtn.addActionListener(e -> {
            int row = quizTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a quiz first.");
                return;
            }
            long quizId = (long) quizModel.getValueAt(row, 0);
            Quiz chosen = null;
            for (Quiz q : store.getQuizzes()) {
                if (q.getId() == quizId) { chosen = q; break; }
            }
            if (chosen == null) return;

            User participant = frame.getSampleUser(Role.PARTICIPANT);
            if (participant == null) {
                JOptionPane.showMessageDialog(this, "No participant user found.");
                return;
            }

            QuizAttemptDialog dialog = new QuizAttemptDialog(frame, chosen, participant, store);
            dialog.setVisible(true);
            refresh();
        });

        refreshBtn.addActionListener(e -> refresh());

        quizTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = quizTable.getSelectedRow();
                if (row >= 0) {
                    long quizId = (long) quizModel.getValueAt(row, 0);
                    Quiz chosen = null;
                    for (Quiz q : store.getQuizzes()) {
                        if (q.getId() == quizId) {
                            chosen = q;
                            break;
                        }
                    }
                    if (chosen != null) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("Title: ").append(chosen.getTitle()).append("\n");
                        sb.append("Description: ").append(chosen.getDescription()).append("\n");
                        sb.append("Duration: ").append(chosen.getDurationMinutes()).append(" minutes\n");
                        sb.append("Number of questions: ").append(chosen.getQuestions().size()).append("\n");
                        quizDetailsArea.setText(sb.toString());
                    }
                } else {
                    quizDetailsArea.setText("");
                }
            }
        });

        attemptTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = attemptTable.getSelectedRow();
                    if (row >= 0) {
                        long attemptId = (long) attemptModel.getValueAt(row, 0);
                        User p = frame.getSampleUser(Role.PARTICIPANT);
                        if (p != null) {
                            for (Attempt a : store.getAttemptsForUser(p)) {
                                if (a.getId() == attemptId) {
                                    showAttemptDetails(a);
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        });
    }

    private void showAttemptDetails(Attempt a) {
        StringBuilder sb = new StringBuilder();
        sb.append("Attempt ID: ").append(a.getId()).append("\n");
        sb.append("Quiz: ").append(a.getQuiz().getTitle()).append("\n");
        sb.append("Score: ").append(a.getScorePercentage()).append("%\n");
        sb.append("Started at: ").append(a.getStartedAt()).append("\n");
        JOptionPane.showMessageDialog(this, sb.toString(), "Attempt Details", JOptionPane.INFORMATION_MESSAGE);
    }

    public void refresh() {
        quizModel.setRowCount(0);
        for (Quiz q : store.getQuizzes()) {
            quizModel.addRow(new Object[]{
                    q.getId(), q.getTitle(), q.getDurationMinutes(), q.getQuestions().size()
            });
        }

        attemptModel.setRowCount(0);
        User p = frame.getSampleUser(Role.PARTICIPANT);
        int count = 0;
        double best = 0.0;
        double sum = 0.0;
        if (p != null) {
            for (Attempt a : store.getAttemptsForUser(p)) {
                attemptModel.addRow(new Object[]{
                        a.getId(), a.getQuiz().getTitle(), a.getScorePercentage()
                });
                count++;
                double sc = a.getScorePercentage();
                sum += sc;
                if (sc > best) best = sc;
            }
        }
        double avg = count == 0 ? 0.0 : (sum / count);
        lblTotalAttempts.setText("Total attempts: " + count + "   ");
        lblBestScore.setText("Best score: " + String.format("%.1f%%   ", best));
        lblAvgScore.setText("Average score: " + String.format("%.1f%%", avg));
        quizDetailsArea.setText("");
    }
}

/* ================ Timed Quiz Dialog ================ */

class QuizAttemptDialog extends JDialog {

    private final Quiz quiz;
    private final User participant;
    private final DataStore store;
    private final Attempt attempt;
    private final Map<Long, ButtonGroup> answerGroups = new HashMap<>();
    private final JLabel timerLabel = new JLabel();
    private final JLabel progressLabel = new JLabel();
    private javax.swing.Timer swingTimer;
    private final LocalDateTime startTime;
    private final int durationMinutes;

    public QuizAttemptDialog(JFrame owner, Quiz quiz, User participant, DataStore store) {
        super(owner, "Quiz: " + quiz.getTitle(), true);
        this.quiz = quiz;
        this.participant = participant;
        this.store = store;
        this.durationMinutes = quiz.getDurationMinutes();
        this.attempt = store.createAttempt(participant, quiz);
        this.startTime = LocalDateTime.now();

        setSize(800, 600);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel title = new JLabel("Quiz: " + quiz.getTitle());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        top.add(title, BorderLayout.WEST);

        JPanel topRight = new JPanel(new GridLayout(2, 1));
        topRight.add(timerLabel);
        topRight.add(progressLabel);
        timerLabel.setFont(timerLabel.getFont().deriveFont(Font.BOLD, 16f));
        timerLabel.setForeground(Color.RED);
        progressLabel.setForeground(Color.DARK_GRAY);
        top.add(topRight, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(center);
        add(scroll, BorderLayout.CENTER);

        int totalQuestions = quiz.getQuestions().size();
        progressLabel.setText("Answered: 0 / " + totalQuestions);

        for (Question q : quiz.getQuestions()) {
            JPanel qp = new JPanel();
            qp.setLayout(new BoxLayout(qp, BoxLayout.Y_AXIS));
            qp.setBorder(BorderFactory.createTitledBorder("Question " + q.getId()));
            JLabel qText = new JLabel("<html>" + q.getText() + "</html>");
            qp.add(qText);
            ButtonGroup group = new ButtonGroup();
            List<String> opts = q.getOptions();
            for (String opt : opts) {
                JRadioButton rb = new JRadioButton(opt);
                rb.addActionListener(e -> updateProgress());
                group.add(rb);
                qp.add(rb);
            }
            answerGroups.put(q.getId(), group);
            center.add(qp);
        }

        JButton submitBtn = new JButton("Submit");
        submitBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to submit the quiz?",
                    "Submit quiz",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                submitAndClose(true);
            }
        });
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(submitBtn);
        add(bottom, BorderLayout.SOUTH);

        startTimer();
    }

    private void updateProgress() {
        int answered = 0;
        int total = quiz.getQuestions().size();
        for (Question q : quiz.getQuestions()) {
            ButtonGroup group = answerGroups.get(q.getId());
            if (group != null) {
                for (Enumeration<AbstractButton> e = group.getElements(); e.hasMoreElements(); ) {
                    AbstractButton b = e.nextElement();
                    if (b.isSelected()) {
                        answered++;
                        break;
                    }
                }
            }
        }
        progressLabel.setText("Answered: " + answered + " / " + total);
    }

    private void startTimer() {
        swingTimer = new javax.swing.Timer(1000, e -> {
            long elapsed = Duration.between(startTime, LocalDateTime.now()).getSeconds();
            long total = durationMinutes * 60L;
            long remaining = total - elapsed;
            if (remaining <= 0) {
                timerLabel.setText("Time: 00:00");
                swingTimer.stop();
                JOptionPane.showMessageDialog(this, "Time is up! Auto-submitting.");
                submitAndClose(false);
            } else {
                long m = remaining / 60;
                long s = remaining % 60;
                timerLabel.setText(String.format("Time: %02d:%02d", m, s));
            }
        });
        swingTimer.start();
    }

    private void stopTimer() {
        if (swingTimer != null) swingTimer.stop();
    }

    private void submitAndClose(boolean manual) {
        stopTimer();

        double totalMarks = 0;
        double scored = 0;

        for (Question q : quiz.getQuestions()) {
            totalMarks += q.getMarks();
            ButtonGroup group = answerGroups.get(q.getId());
            if (group == null) continue;
            int chosenIndex = -1;
            int idx = 0;
            for (Enumeration<AbstractButton> e = group.getElements(); e.hasMoreElements(); ) {
                AbstractButton b = e.nextElement();
                if (b.isSelected()) {
                    chosenIndex = idx;
                    break;
                }
                idx++;
            }
            if (chosenIndex == q.getCorrectIndex()) {
                scored += q.getMarks();
            }
            attempt.setAnswer(q.getId(), chosenIndex);
        }

        attempt.setFinishedAt(LocalDateTime.now());

        double perc = totalMarks == 0 ? 0 : (scored / totalMarks) * 100.0;
        perc = Math.round(perc * 10.0) / 10.0;
        attempt.setScorePercentage(perc);

        store.updateAttempt(attempt);

        String msg = (manual ? "Quiz submitted!" : "Time over. Quiz auto-submitted!") +
                "\nScore: " + perc + "%";
        JOptionPane.showMessageDialog(this,
                msg,
                "Result", JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }
}
