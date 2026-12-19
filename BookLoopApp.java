import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BookLoopApp {

    private static final String DATA_FILE = "bookloop_data_v4.ser";

    enum BookStatus {
        AVAILABLE("Available"),
        PENDING("Pending"),
        BORROWED("Borrowed");

        private final String label;
        BookStatus(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    static class RatingEntry implements Serializable {
        final String raterName;
        final String targetName;
        final int stars; // 1..5
        final String comment;

        RatingEntry(String raterName, String targetName, int stars, String comment) {
            this.raterName = raterName;
            this.targetName = targetName;
            this.stars = stars;
            this.comment = comment;
        }
    }

    static class UserProfile implements Serializable {
        final String fullName;
        final String contactMethod;
        final String university;
        final String department;
        final String governorate;

        UserProfile(String fullName, String contactMethod, String university,
                    String department, String governorate) {
            this.fullName = fullName;
            this.contactMethod = contactMethod;
            this.university = university;
            this.department = department;
            this.governorate = governorate;
        }
    }

    static class Book implements Serializable {
        final String id;
        final String title;
        final String author;
        final String publicationYear;
        final String category;
        final String governorate;
        final String coverImagePath;
        final UserProfile owner;
        BookStatus status;

        Book(String title, String author, String publicationYear, String category,
             String governorate, String coverImagePath, UserProfile owner, BookStatus status) {
            this.id = UUID.randomUUID().toString().substring(0, 8);
            this.title = title;
            this.author = author;
            this.publicationYear = publicationYear;
            this.category = category;
            this.governorate = governorate;
            this.coverImagePath = coverImagePath;
            this.owner = owner;
            this.status = status;
        }
    }

    static class BorrowRequest implements Serializable {
        final String requestId;
        final String bookId;
        final String bookTitle;
        final String borrowerName;
        final String ownerName;
        final String pickupDate;
        final String returnDate;
        final String meetupPoint; // Optional
        final String contactMethod;
        String state; // Pending, Accepted, Declined

        BorrowRequest(String bookId, String bookTitle, String borrowerName, String ownerName,
                      String pickupDate, String returnDate, String meetupPoint, String contactMethod) {
            this.requestId = UUID.randomUUID().toString().substring(0, 6);
            this.bookId = bookId;
            this.bookTitle = bookTitle;
            this.borrowerName = borrowerName;
            this.ownerName = ownerName;
            this.pickupDate = pickupDate;
            this.returnDate = returnDate;
            this.meetupPoint = meetupPoint;
            this.contactMethod = contactMethod;
            this.state = "Pending";
        }
    }

    static class AppStore implements Serializable {
        final List<Book> books = new ArrayList<>();
        final List<BorrowRequest> requests = new ArrayList<>();
        final List<RatingEntry> ratings = new ArrayList<>();

        static AppStore loadOrSeed() {
            File f = new File(DATA_FILE);
            if (f.exists()) {
                try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
                    return (AppStore) ois.readObject();
                } catch (Exception ignored) {
                }
            }
            AppStore store = new AppStore();
            UserProfile anna = new UserProfile(
                    "Anna", "anna.uni@example.edu", "University of Baghdad",
                    "History", "Baghdad"
            );
            UserProfile tariq = new UserProfile(
                    "Tariq", "In-App Message", "Al-Mustansiriya University",
                    "Political Science", "Basra"
            );
            store.books.add(new Book(
                    "History of Political Thought", "George Sabine", "1973",
                    "Politics", "Baghdad", "", anna, BookStatus.AVAILABLE
            ));
            store.books.add(new Book(
                    "Archival Methods in Modern History", "Mary Lynn Rampolla", "2018",
                    "History", "Baghdad", "", anna, BookStatus.AVAILABLE
            ));
            store.books.add(new Book(
                    "Comparative Constitutionalism", "Ran Hirschl", "2011",
                    "Law & Politics", "Basra", "", tariq, BookStatus.BORROWED
            ));
            store.ratings.add(new RatingEntry("Tariq", "Anna", 5, "Clear coordination and well-kept book."));
            store.ratings.add(new RatingEntry("Anna", "Tariq", 4, "Returned on time."));
            store.save();
            return store;
        }

        double averageRatingFor(String targetName) {
            int sum = 0;
            int count = 0;
            for (RatingEntry r : ratings) {
                if (r.targetName.equalsIgnoreCase(targetName)) {
                    sum += r.stars;
                    count++;
                }
            }
            return count == 0 ? 0.0 : (double) sum / count;
        }

        int ratingCountFor(String targetName) {
            int count = 0;
            for (RatingEntry r : ratings) {
                if (r.targetName.equalsIgnoreCase(targetName)) {
                    count++;
                }
            }
            return count;
        }

        String ratingSummary(String targetName) {
            int count = ratingCountFor(targetName);
            if (count == 0) return "No ratings yet";
            return String.format("%.1f / 5 (%d)", averageRatingFor(targetName), count);
        }

        void save() {
            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
                oos.writeObject(this);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            AppStore store = AppStore.loadOrSeed();
            new UnifiedLoginFrame(store).setVisible(true);
        });
    }

    // ---------------- Login ----------------
    static class UnifiedLoginFrame extends JFrame {
        UnifiedLoginFrame(AppStore store) {
            super("BookLoop — Sign In");
            setDefaultCloseOperation(EXIT_ON_CLOSE);
            setSize(480, 340);
            setLocationRelativeTo(null);
            applyLtr(this);

            JPanel root = new JPanel(new BorderLayout(12, 12));
            root.setBorder(new EmptyBorder(18, 18, 18, 18));
            root.setBackground(new Color(0xF7, 0xF3, 0xEE));

            JLabel title = new JLabel("BookLoop Sign In");
            title.setFont(new Font("SansSerif", Font.BOLD, 20));
            title.setForeground(new Color(0x11, 0x11, 0x11));
            root.add(title, BorderLayout.NORTH);

            JPanel form = new JPanel(new GridLayout(5, 2, 10, 10));
            form.setOpaque(false);

            JTextField txtName = new JTextField("Aad");
            JTextField txtContact = new JTextField("aad.uni@example.edu");
            JTextField txtUni = new JTextField("University of Baghdad");
            JTextField txtDept = new JTextField("Political Science");
            JComboBox<String> cmbGov = new JComboBox<>(new String[]{
                    "Baghdad", "Basra", "Nineveh", "Najaf", "Karbala", "Erbil", "Babylon"
            });

            form.add(new JLabel("Full Name:"));
            form.add(txtName);
            form.add(new JLabel("Contact Method:"));
            form.add(txtContact);
            form.add(new JLabel("University:"));
            form.add(txtUni);
            form.add(new JLabel("Department:"));
            form.add(txtDept);
            form.add(new JLabel("Governorate:"));
            form.add(cmbGov);

            root.add(form, BorderLayout.CENTER);

            JButton btnEnter = new JButton("Continue");
            btnEnter.setBackground(new Color(0xE6, 0xDC, 0xD2));
            btnEnter.setForeground(Color.BLACK);
            btnEnter.setFocusPainted(false);

            btnEnter.addActionListener(e -> {
                String name = txtName.getText().trim();
                String contact = txtContact.getText().trim();
                String uni = txtUni.getText().trim();
                String dept = txtDept.getText().trim();
                String gov = (String) cmbGov.getSelectedItem();

                if (name.isEmpty() || contact.isEmpty() || uni.isEmpty() || dept.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please fill in all fields.",
                            "Validation", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                UserProfile user = new UserProfile(name, contact, uni, dept, gov);
                new MainWorkspaceFrame(store, user).setVisible(true);
                dispose();
            });

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            footer.setOpaque(false);
            footer.add(btnEnter);
            root.add(footer, BorderLayout.SOUTH);

            setContentPane(root);
        }
    }

    // ---------------- Main Workspace (Hamburger Menu + Add Book + Search + Book Cards) ----------------
    static class MainWorkspaceFrame extends JFrame {
        private final AppStore store;
        private final UserProfile currentUser;
        private final JPanel drawerMenu;
        private final JPanel searchBar;
        private final JTextField txtSearch = new JTextField(20);
        private final JComboBox<String> cmbGovFilter = new JComboBox<>(new String[]{
                "All Governorates", "Baghdad", "Basra", "Nineveh", "Najaf", "Karbala", "Erbil", "Babylon"
        });
        private final JPanel cardsGrid;

        MainWorkspaceFrame(AppStore store, UserProfile currentUser) {
            super("BookLoop — " + currentUser.fullName);
            this.store = store;
            this.currentUser = currentUser;

            setDefaultCloseOperation(EXIT_ON_CLOSE);
            setSize(1040, 650);
            setLocationRelativeTo(null);
            applyLtr(this);

            JPanel root = new JPanel(new BorderLayout(10, 10));
            root.setBorder(new EmptyBorder(10, 10, 10, 10));
            root.setBackground(new Color(0xF7, 0xF3, 0xEE));

            // Top bar with Hamburger button (☰)
            JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
            topBar.setOpaque(false);

            JButton btnMenu = new JButton("\u2630");
            btnMenu.setFont(new Font("SansSerif", Font.BOLD, 18));
            btnMenu.setFocusPainted(false);
            btnMenu.setBackground(new Color(0xE6, 0xDC, 0xD2));
            btnMenu.setForeground(Color.BLACK);

            JLabel lblBrand = new JLabel("BookLoop  |  " + currentUser.fullName
                    + " (" + currentUser.governorate + ")  |  Rating: " + store.ratingSummary(currentUser.fullName));
            lblBrand.setFont(new Font("SansSerif", Font.BOLD, 13));
            lblBrand.setForeground(Color.BLACK);

            topBar.add(btnMenu);
            topBar.add(lblBrand);
            root.add(topBar, BorderLayout.NORTH);

            // Collapsible sidebar drawer (black text on light warm surface for high contrast)
            drawerMenu = new JPanel();
            drawerMenu.setLayout(new BoxLayout(drawerMenu, BoxLayout.Y_AXIS));
            drawerMenu.setPreferredSize(new Dimension(195, 0));
            drawerMenu.setBackground(new Color(0xEA, 0xE1, 0xD7));
            drawerMenu.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xC6, 0xB8, 0xA8), 1),
                    new EmptyBorder(14, 10, 14, 10)
            ));
            drawerMenu.setVisible(false);

            JButton btnHome = createDrawerButton("Home");
            JButton btnSearch = createDrawerButton("Search");
            JButton btnAddBook = createDrawerButton("Add Book");
            JButton btnRequests = createDrawerButton("My Requests");
            JButton btnSwitch = createDrawerButton("Switch Account");

            drawerMenu.add(btnHome);
            drawerMenu.add(Box.createVerticalStrut(8));
            drawerMenu.add(btnSearch);
            drawerMenu.add(Box.createVerticalStrut(8));
            drawerMenu.add(btnAddBook);
            drawerMenu.add(Box.createVerticalStrut(8));
            drawerMenu.add(btnRequests);
            drawerMenu.add(Box.createVerticalGlue());
            drawerMenu.add(btnSwitch);

            root.add(drawerMenu, BorderLayout.WEST);

            // Search bar (hidden until "Search" is clicked)
            searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
            searchBar.setBackground(new Color(0xEF, 0xE6, 0xDC));
            searchBar.setBorder(new EmptyBorder(6, 10, 6, 10));
            searchBar.setVisible(false);

            JLabel lblSearch = new JLabel("Search (Title / Author):");
            lblSearch.setForeground(Color.BLACK);
            searchBar.add(lblSearch);
            searchBar.add(txtSearch);
            searchBar.add(cmbGovFilter);

            JButton btnApply = new JButton("Apply");
            btnApply.setForeground(Color.BLACK);
            btnApply.setBackground(new Color(0xDF, 0xD3, 0xC6));

            JButton btnReset = new JButton("Reset");
            btnReset.setForeground(Color.BLACK);
            btnReset.setBackground(new Color(0xDF, 0xD3, 0xC6));

            searchBar.add(btnApply);
            searchBar.add(btnReset);

            // Center: Book cover cards grid
            cardsGrid = new JPanel(new GridLayout(0, 3, 16, 16));
            cardsGrid.setOpaque(false);
            cardsGrid.setBorder(new EmptyBorder(8, 8, 8, 8));

            JScrollPane scrollPane = new JScrollPane(cardsGrid);
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
            scrollPane.getViewport().setBackground(new Color(0xF7, 0xF3, 0xEE));
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);

            JPanel centerWrapper = new JPanel(new BorderLayout(6, 6));
            centerWrapper.setOpaque(false);
            centerWrapper.add(searchBar, BorderLayout.NORTH);
            centerWrapper.add(scrollPane, BorderLayout.CENTER);
            root.add(centerWrapper, BorderLayout.CENTER);

            // Actions
            btnMenu.addActionListener(e -> {
                drawerMenu.setVisible(!drawerMenu.isVisible());
                root.revalidate();
            });

            btnHome.addActionListener(e -> {
                drawerMenu.setVisible(false);
                searchBar.setVisible(false);
                txtSearch.setText("");
                cmbGovFilter.setSelectedIndex(0);
                rebuildCards();
                root.revalidate();
            });

            btnSearch.addActionListener(e -> {
                drawerMenu.setVisible(false);
                searchBar.setVisible(true);
                txtSearch.requestFocusInWindow();
                root.revalidate();
            });

            btnAddBook.addActionListener(e -> {
                drawerMenu.setVisible(false);
                new AddBookDialog(this, store, currentUser).setVisible(true);
                rebuildCards();
            });

            btnApply.addActionListener(e -> rebuildCards());

            btnReset.addActionListener(e -> {
                txtSearch.setText("");
                cmbGovFilter.setSelectedIndex(0);
                rebuildCards();
            });

            txtSearch.addActionListener(e -> rebuildCards());

            btnRequests.addActionListener(e -> {
                drawerMenu.setVisible(false);
                new RequestsDialog(this, store, currentUser).setVisible(true);
                lblBrand.setText("BookLoop  |  " + currentUser.fullName
                        + " (" + currentUser.governorate + ")  |  Rating: " + store.ratingSummary(currentUser.fullName));
            });

            btnSwitch.addActionListener(e -> {
                new UnifiedLoginFrame(store).setVisible(true);
                dispose();
            });

            setContentPane(root);
            rebuildCards();
        }

        private JButton createDrawerButton(String label) {
            JButton btn = new JButton(label);
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            btn.setBackground(Color.WHITE);
            btn.setForeground(Color.BLACK);
            btn.setFont(new Font("SansSerif", Font.BOLD, 13));
            btn.setFocusPainted(false);
            return btn;
        }

        private void rebuildCards() {
            String query = txtSearch.getText().trim().toLowerCase();
            String selectedGov = (String) cmbGovFilter.getSelectedItem();

            cardsGrid.removeAll();
            for (Book b : store.books) {
                boolean matchesQuery = query.isEmpty()
                        || b.title.toLowerCase().contains(query)
                        || b.author.toLowerCase().contains(query)
                        || b.category.toLowerCase().contains(query);
                boolean matchesGov = selectedGov == null
                        || selectedGov.startsWith("All")
                        || b.governorate.equalsIgnoreCase(selectedGov);

                if (matchesQuery && matchesGov) {
                    cardsGrid.add(createBookCard(b));
                }
            }

            if (cardsGrid.getComponentCount() == 0) {
                JLabel empty = new JLabel("No matching books found.", SwingConstants.CENTER);
                empty.setFont(new Font("SansSerif", Font.ITALIC, 15));
                empty.setForeground(Color.BLACK);
                cardsGrid.add(empty);
            }

            cardsGrid.revalidate();
            cardsGrid.repaint();
        }

        private JPanel createBookCard(Book book) {
            JPanel card = new JPanel(new BorderLayout(6, 6));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xD8, 0xCC, 0xC0), 1),
                    new EmptyBorder(10, 10, 10, 10)
            ));
            card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel cover = new JLabel("", SwingConstants.CENTER);
            cover.setPreferredSize(new Dimension(220, 190));
            cover.setOpaque(true);
            cover.setBackground(new Color(0xEF, 0xE6, 0xDC));

            ImageIcon icon = loadCover(book, 220, 190);
            if (icon != null) {
                cover.setIcon(icon);
            } else {
                cover.setText("<html><center><b>" + book.title + "</b><br/>" + book.publicationYear + "</center></html>");
            }

            JPanel info = new JPanel(new GridLayout(3, 1, 2, 2));
            info.setOpaque(false);

            JLabel lblTitle = new JLabel(book.title);
            lblTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
            lblTitle.setForeground(Color.BLACK);
            JLabel lblMeta = new JLabel(book.author + " • " + book.governorate);
            lblMeta.setForeground(Color.BLACK);
            JLabel lblStatus = new JLabel(book.status.toString());
            lblStatus.setForeground(book.status == BookStatus.AVAILABLE
                    ? new Color(0x1E, 0x5E, 0x2F)
                    : new Color(0x8A, 0x4B, 0x08));

            info.add(lblTitle);
            info.add(lblMeta);
            info.add(lblStatus);

            card.add(cover, BorderLayout.CENTER);
            card.add(info, BorderLayout.SOUTH);

            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    new BookDetailsDialog(MainWorkspaceFrame.this, store, currentUser, book).setVisible(true);
                    rebuildCards();
                }
            });

            return card;
        }

        private ImageIcon loadCover(Book book, int w, int h) {
            if (book.coverImagePath != null && !book.coverImagePath.isBlank()) {
                File f = new File(book.coverImagePath);
                if (f.exists()) {
                    Image scaled = new ImageIcon(f.getAbsolutePath()).getImage()
                            .getScaledInstance(w, h, Image.SCALE_SMOOTH);
                    return new ImageIcon(scaled);
                }
            }
            return null;
        }
    }

    // ---------------- Add Book Dialog ----------------
    static class AddBookDialog extends JDialog {
        private String selectedCoverPath = "";

        AddBookDialog(Frame parent, AppStore store, UserProfile owner) {
            super(parent, "Add Book to BookLoop", true);
            setSize(460, 360);
            setLocationRelativeTo(parent);
            applyLtr(this);

            JPanel root = new JPanel(new BorderLayout(10, 10));
            root.setBorder(new EmptyBorder(16, 16, 16, 16));
            root.setBackground(new Color(0xF7, 0xF3, 0xEE));

            JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
            form.setOpaque(false);

            JTextField txtTitle = new JTextField();
            JTextField txtAuthor = new JTextField();
            JTextField txtYear = new JTextField("2022");
            JComboBox<String> cmbCategory = new JComboBox<>(new String[]{
                    "History", "Politics", "Law & Politics", "Literature"
            });
            JComboBox<String> cmbGov = new JComboBox<>(new String[]{
                    owner.governorate, "Baghdad", "Basra", "Nineveh", "Najaf", "Karbala", "Erbil", "Babylon"
            });
            JButton btnChooseCover = new JButton("Choose Cover Image");
            btnChooseCover.setForeground(Color.BLACK);
            JLabel lblCoverFile = new JLabel("Optional (default cover)");
            lblCoverFile.setForeground(Color.BLACK);

            btnChooseCover.addActionListener(e -> {
                JFileChooser chooser = new JFileChooser();
                if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                    selectedCoverPath = chooser.getSelectedFile().getAbsolutePath();
                    lblCoverFile.setText(chooser.getSelectedFile().getName());
                }
            });

            form.add(new JLabel("Title:"));
            form.add(txtTitle);
            form.add(new JLabel("Author:"));
            form.add(txtAuthor);
            form.add(new JLabel("Publication Year:"));
            form.add(txtYear);
            form.add(new JLabel("Category:"));
            form.add(cmbCategory);
            form.add(new JLabel("Governorate:"));
            form.add(cmbGov);
            form.add(btnChooseCover);
            form.add(lblCoverFile);

            root.add(form, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actions.setOpaque(false);
            JButton btnCancel = new JButton("Cancel");
            JButton btnPublish = new JButton("Publish");
            btnCancel.setForeground(Color.BLACK);
            btnPublish.setForeground(Color.BLACK);

            btnCancel.addActionListener(e -> dispose());
            btnPublish.addActionListener(e -> {
                String title = txtTitle.getText().trim();
                String author = txtAuthor.getText().trim();
                String year = txtYear.getText().trim();
                if (title.isEmpty() || author.isEmpty() || year.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please fill Title, Author, and Year.");
                    return;
                }
                Book book = new Book(
                        title, author, year,
                        (String) cmbCategory.getSelectedItem(),
                        (String) cmbGov.getSelectedItem(),
                        selectedCoverPath, owner, BookStatus.AVAILABLE
                );
                store.books.add(0, book);
                store.save();
                dispose();
            });

            actions.add(btnCancel);
            actions.add(btnPublish);
            root.add(actions, BorderLayout.SOUTH);

            setContentPane(root);
        }
    }

    // ---------------- Book Details Page (with Clickable Owner + Rating) ----------------
    static class BookDetailsDialog extends JDialog {
        BookDetailsDialog(Frame parent, AppStore store, UserProfile currentUser, Book book) {
            super(parent, "Book Details — " + book.title, true);
            setSize(520, 410);
            setLocationRelativeTo(parent);
            applyLtr(this);

            JPanel root = new JPanel(new BorderLayout(12, 12));
            root.setBorder(new EmptyBorder(18, 18, 18, 18));
            root.setBackground(new Color(0xF7, 0xF3, 0xEE));

            JLabel heading = new JLabel(book.title);
            heading.setFont(new Font("SansSerif", Font.BOLD, 19));
            heading.setForeground(Color.BLACK);
            root.add(heading, BorderLayout.NORTH);

            JPanel infoBox = new JPanel();
            infoBox.setLayout(new BoxLayout(infoBox, BoxLayout.Y_AXIS));
            infoBox.setBackground(Color.WHITE);
            infoBox.setBorder(new EmptyBorder(16, 16, 16, 16));

            infoBox.add(new JLabel("Author: " + book.author));
            infoBox.add(Box.createVerticalStrut(8));
            infoBox.add(new JLabel("Publication Year: " + book.publicationYear));
            infoBox.add(Box.createVerticalStrut(8));
            infoBox.add(new JLabel("Category: " + book.category));
            infoBox.add(Box.createVerticalStrut(8));
            infoBox.add(new JLabel("Governorate: " + book.governorate));
            infoBox.add(Box.createVerticalStrut(8));
            infoBox.add(new JLabel("Status: " + book.status));
            infoBox.add(Box.createVerticalStrut(14));

            JPanel ownerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            ownerRow.setOpaque(false);
            ownerRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblOwnerPrefix = new JLabel("Owner: ");
            lblOwnerPrefix.setFont(new Font("SansSerif", Font.BOLD, 14));
            lblOwnerPrefix.setForeground(Color.BLACK);

            JButton btnOwnerLink = new JButton("<html><u>" + book.owner.fullName + "</u></html>");
            btnOwnerLink.setBorderPainted(false);
            btnOwnerLink.setContentAreaFilled(false);
            btnOwnerLink.setFocusPainted(false);
            btnOwnerLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnOwnerLink.setForeground(new Color(0x1D, 0x4E, 0x89));
            btnOwnerLink.setFont(new Font("SansSerif", Font.BOLD, 14));
            btnOwnerLink.addActionListener(e -> new OwnerProfileDialog(parent, store, book.owner).setVisible(true));

            JLabel lblOwnerRating = new JLabel("  (" + store.ratingSummary(book.owner.fullName) + ")");
            lblOwnerRating.setForeground(Color.BLACK);

            ownerRow.add(lblOwnerPrefix);
            ownerRow.add(btnOwnerLink);
            ownerRow.add(lblOwnerRating);
            infoBox.add(ownerRow);

            root.add(infoBox, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actions.setOpaque(false);

            JButton btnClose = new JButton("Close");
            btnClose.setForeground(Color.BLACK);
            btnClose.addActionListener(e -> dispose());

            JButton btnBorrow = new JButton("Request Borrow");
            btnBorrow.setForeground(Color.BLACK);
            btnBorrow.setEnabled(book.status == BookStatus.AVAILABLE
                    && !book.owner.fullName.equalsIgnoreCase(currentUser.fullName));
            btnBorrow.addActionListener(e -> {
                new BorrowDialog(parent, store, currentUser, book).setVisible(true);
                dispose();
            });

            actions.add(btnClose);
            actions.add(btnBorrow);
            root.add(actions, BorderLayout.SOUTH);

            setContentPane(root);
        }
    }

    // ---------------- Owner Account Dialog (with Rating Summary & Comments) ----------------
    static class OwnerProfileDialog extends JDialog {
        OwnerProfileDialog(Frame parent, AppStore store, UserProfile owner) {
            super(parent, "Owner Account — " + owner.fullName, true);
            setSize(460, 360);
            setLocationRelativeTo(parent);
            applyLtr(this);

            JPanel root = new JPanel(new BorderLayout(10, 10));
            root.setBorder(new EmptyBorder(14, 14, 14, 14));

            JPanel panel = new JPanel(new GridLayout(6, 2, 8, 8));
            addField(panel, "Full Name:", owner.fullName);
            addField(panel, "Contact Method:", owner.contactMethod);
            addField(panel, "University:", owner.university);
            addField(panel, "Department:", owner.department);
            addField(panel, "Governorate:", owner.governorate);
            addField(panel, "Rating:", store.ratingSummary(owner.fullName));
            root.add(panel, BorderLayout.NORTH);

            StringBuilder sb = new StringBuilder();
            for (RatingEntry r : store.ratings) {
                if (r.targetName.equalsIgnoreCase(owner.fullName)) {
                    sb.append("★ ").append(r.stars).append("/5 by ").append(r.raterName);
                    if (r.comment != null && !r.comment.isBlank()) {
                        sb.append(" — ").append(r.comment);
                    }
                    sb.append("\n");
                }
            }
            JTextArea reviews = new JTextArea(sb.length() == 0 ? "No reviews yet." : sb.toString());
            reviews.setEditable(false);
            root.add(new JScrollPane(reviews), BorderLayout.CENTER);

            setContentPane(root);
        }

        private void addField(JPanel panel, String label, String value) {
            panel.add(new JLabel(label));
            JTextField field = new JTextField(value);
            field.setEditable(false);
            panel.add(field);
        }
    }

    // ---------------- Borrow Request Dialog (Optional Meetup Point) ----------------
    static class BorrowDialog extends JDialog {
        BorrowDialog(Frame parent, AppStore store, UserProfile borrower, Book book) {
            super(parent, "Request Borrow — " + book.title, true);
            setSize(440, 270);
            setLocationRelativeTo(parent);
            applyLtr(this);

            JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
            form.setBorder(new EmptyBorder(14, 14, 14, 14));

            JTextField txtPickup = new JTextField("2026-12-22");
            JTextField txtReturn = new JTextField("2027-01-05");
            JTextField txtMeetup = new JTextField(""); // Optional text field (not a dropdown)

            form.add(new JLabel("Pickup Date:"));
            form.add(txtPickup);
            form.add(new JLabel("Return Date:"));
            form.add(txtReturn);
            form.add(new JLabel("Meetup Point (Optional):"));
            form.add(txtMeetup);
            form.add(new JLabel("Your Contact:"));
            form.add(new JLabel(borrower.contactMethod));

            JButton btnCancel = new JButton("Cancel");
            JButton btnSend = new JButton("Send Request");
            btnCancel.setForeground(Color.BLACK);
            btnSend.setForeground(Color.BLACK);

            btnCancel.addActionListener(e -> dispose());
            btnSend.addActionListener(e -> {
                String meetup = txtMeetup.getText().trim();
                BorrowRequest req = new BorrowRequest(
                        book.id, book.title, borrower.fullName, book.owner.fullName,
                        txtPickup.getText().trim(), txtReturn.getText().trim(),
                        meetup.isEmpty() ? "Not specified" : meetup, borrower.contactMethod
                );
                store.requests.add(req);
                book.status = BookStatus.PENDING;
                store.save();
                JOptionPane.showMessageDialog(this, "Request sent. Status updated to Pending.");
                dispose();
            });

            form.add(btnCancel);
            form.add(btnSend);
            setContentPane(form);
        }
    }

    // ---------------- Requests Dialog (Accept / Decline + Rate Borrower or Owner) ----------------
    static class RequestsDialog extends JDialog {
        RequestsDialog(Frame parent, AppStore store, UserProfile user) {
            super(parent, "My Requests", true);
            setSize(780, 360);
            setLocationRelativeTo(parent);
            applyLtr(this);

            String[] cols = {"ID", "Book", "Borrower", "Owner", "Pickup", "Return", "Meetup", "State"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            JTable table = new JTable(model);

            for (BorrowRequest r : store.requests) {
                if (r.borrowerName.equalsIgnoreCase(user.fullName) || r.ownerName.equalsIgnoreCase(user.fullName)) {
                    model.addRow(new Object[]{
                            r.requestId, r.bookTitle, r.borrowerName, r.ownerName,
                            r.pickupDate, r.returnDate, r.meetupPoint, r.state
                    });
                }
            }

            JButton btnAccept = new JButton("Accept");
            JButton btnDecline = new JButton("Decline");
            JButton btnRate = new JButton("Rate Other User");
            btnAccept.setForeground(Color.BLACK);
            btnDecline.setForeground(Color.BLACK);
            btnRate.setForeground(Color.BLACK);

            btnAccept.addActionListener(e -> decide(table, model, store, user, true));
            btnDecline.addActionListener(e -> decide(table, model, store, user, false));
            btnRate.addActionListener(e -> rateOtherUser(table, model, store, user));

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            bottom.add(btnAccept);
            bottom.add(btnDecline);
            bottom.add(btnRate);

            JPanel root = new JPanel(new BorderLayout(8, 8));
            root.setBorder(new EmptyBorder(12, 12, 12, 12));
            root.add(new JScrollPane(table), BorderLayout.CENTER);
            root.add(bottom, BorderLayout.SOUTH);
            setContentPane(root);
        }

        private void decide(JTable table, DefaultTableModel model, AppStore store, UserProfile user, boolean accept) {
            int row = table.getSelectedRow();
            if (row < 0) return;
            String id = (String) model.getValueAt(row, 0);
            BorrowRequest req = store.requests.stream().filter(r -> r.requestId.equals(id)).findFirst().orElse(null);
            if (req == null) return;
            if (!req.ownerName.equalsIgnoreCase(user.fullName)) {
                JOptionPane.showMessageDialog(this, "Only the book owner can accept or decline.");
                return;
            }
            req.state = accept ? "Accepted" : "Declined";
            store.books.stream().filter(b -> b.id.equals(req.bookId)).findFirst()
                    .ifPresent(b -> b.status = accept ? BookStatus.BORROWED : BookStatus.AVAILABLE);
            store.save();
            model.setValueAt(req.state, row, 7);
        }

        private void rateOtherUser(JTable table, DefaultTableModel model, AppStore store, UserProfile user) {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a request first.");
                return;
            }
            String state = (String) model.getValueAt(row, 7);
            if (!"Accepted".equalsIgnoreCase(state)) {
                JOptionPane.showMessageDialog(this, "You can rate after the request is Accepted.");
                return;
            }
            String borrower = (String) model.getValueAt(row, 2);
            String owner = (String) model.getValueAt(row, 3);
            String target = borrower.equalsIgnoreCase(user.fullName) ? owner : borrower;

            Integer[] starsChoices = {5, 4, 3, 2, 1};
            Integer stars = (Integer) JOptionPane.showInputDialog(
                    this, "Rate " + target + " (1-5):", "Rate User",
                    JOptionPane.PLAIN_MESSAGE, null, starsChoices, 5
            );
            if (stars == null) return;

            String comment = JOptionPane.showInputDialog(this, "Optional comment:", "");
            store.ratings.add(new RatingEntry(user.fullName, target, stars, comment == null ? "" : comment.trim()));
            store.save();
            JOptionPane.showMessageDialog(this, "Rating saved for " + target + " (" + store.ratingSummary(target) + ").");
        }
    }

    private static void applyLtr(Component c) {
        c.applyComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
    }
}