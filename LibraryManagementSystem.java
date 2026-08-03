import java.io.*;
import java.util.*;

public class LibraryManagementSystem {

    public static void main(String[] args) {
        Library library = new Library();
        library.loadData();
        ConsoleUI ui = new ConsoleUI(library);
        ui.run();
        library.saveData();
        System.out.println("\nAll data saved. Goodbye!");
    }
}

class Book {
    private String isbn;
    private String title;
    private String author;
    private int totalCopies;
    private int availableCopies;

    public Book(String isbn, String title, String author, int totalCopies, int availableCopies) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
    }

    public String getIsbn() { return isbn; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    public void setTotalCopies(int totalCopies) { this.totalCopies = totalCopies; }
    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }

    public void addCopies(int n) {
        this.totalCopies += n;
        this.availableCopies += n;
    }

    public String toLine() {
        return isbn + "|" + title + "|" + author + "|" + totalCopies + "|" + availableCopies;
    }

    public static Book fromLine(String line) {
        String[] p = line.split("\\|", -1);
        return new Book(p[0], p[1], p[2], Integer.parseInt(p[3]), Integer.parseInt(p[4]));
    }

    @Override
    public String toString() {
        return String.format("%-12s | %-30s | %-20s | Total: %-4d | Available: %-4d",
                isbn, title, author, totalCopies, availableCopies);
    }
}

class Member {
    private String id;
    private String name;
    private String phone;
    private Set<String> borrowedIsbns = new LinkedHashSet<>();

    public Member(String id, String name, String phone) {
        this.id = id;
        this.name = name;
        this.phone = phone;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public Set<String> getBorrowedIsbns() { return borrowedIsbns; }

    public void borrow(String isbn) { borrowedIsbns.add(isbn); }
    public void returnBook(String isbn) { borrowedIsbns.remove(isbn); }

    public String toLine() {
        return id + "|" + name + "|" + phone + "|" + String.join(",", borrowedIsbns);
    }

    public static Member fromLine(String line) {
        String[] p = line.split("\\|", -1);
        Member m = new Member(p[0], p[1], p[2]);
        if (p.length > 3 && !p[3].isEmpty()) {
            for (String isbn : p[3].split(",")) {
                m.borrowedIsbns.add(isbn);
            }
        }
        return m;
    }

    @Override
    public String toString() {
        return String.format("%-8s | %-20s | %-15s | Borrowed: %s",
                id, name, phone, borrowedIsbns.isEmpty() ? "-" : borrowedIsbns);
    }
}

class Library {
    private static final String BOOKS_FILE = "books.txt";
    private static final String MEMBERS_FILE = "members.txt";
    private static final String LOG_FILE = "transactions.txt";

    private final Map<String, Book> books = new LinkedHashMap<>();
    private final Map<String, Member> members = new LinkedHashMap<>();

    public boolean addBook(String isbn, String title, String author, int copies) {
        if (books.containsKey(isbn)) {
            books.get(isbn).addCopies(copies);
            return false;
        }
        books.put(isbn, new Book(isbn, title, author, copies, copies));
        return true;
    }

    public boolean removeBook(String isbn) {
        Book b = books.get(isbn);
        if (b == null) return false;
        if (b.getAvailableCopies() != b.getTotalCopies()) {
            return false;
        }
        books.remove(isbn);
        return true;
    }

    public Collection<Book> getAllBooks() {
        return books.values();
    }

    public List<Book> searchBooks(String keyword) {
        String k = keyword.toLowerCase();
        List<Book> result = new ArrayList<>();
        for (Book b : books.values()) {
            if (b.getIsbn().toLowerCase().contains(k)
                    || b.getTitle().toLowerCase().contains(k)
                    || b.getAuthor().toLowerCase().contains(k)) {
                result.add(b);
            }
        }
        return result;
    }

    public Book getBook(String isbn) {
        return books.get(isbn);
    }

    public boolean addMember(String id, String name, String phone) {
        if (members.containsKey(id)) return false;
        members.put(id, new Member(id, name, phone));
        return true;
    }

    public Collection<Member> getAllMembers() {
        return members.values();
    }

    public Member getMember(String id) {
        return members.get(id);
    }

    public String issueBook(String memberId, String isbn) {
        Member m = members.get(memberId);
        if (m == null) return "No member found with ID: " + memberId;
        Book b = books.get(isbn);
        if (b == null) return "No book found with ISBN: " + isbn;
        if (b.getAvailableCopies() <= 0) return "No available copies of \"" + b.getTitle() + "\" right now.";
        if (m.getBorrowedIsbns().contains(isbn)) return m.getName() + " has already borrowed this book.";

        b.setAvailableCopies(b.getAvailableCopies() - 1);
        m.borrow(isbn);
        log("ISSUE  | member=" + memberId + " | isbn=" + isbn);
        return "SUCCESS: \"" + b.getTitle() + "\" issued to " + m.getName() + ".";
    }

    public String returnBook(String memberId, String isbn) {
        Member m = members.get(memberId);
        if (m == null) return "No member found with ID: " + memberId;
        Book b = books.get(isbn);
        if (b == null) return "No book found with ISBN: " + isbn;
        if (!m.getBorrowedIsbns().contains(isbn)) return m.getName() + " did not borrow this book.";

        b.setAvailableCopies(b.getAvailableCopies() + 1);
        m.returnBook(isbn);
        log("RETURN | member=" + memberId + " | isbn=" + isbn);
        return "SUCCESS: \"" + b.getTitle() + "\" returned by " + m.getName() + ".";
    }

    private void log(String entry) {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(LOG_FILE, true))) {
            w.write(new Date() + " | " + entry);
            w.newLine();
        } catch (IOException e) {
            System.out.println("Warning: could not write transaction log (" + e.getMessage() + ")");
        }
    }

    public void saveData() {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(BOOKS_FILE))) {
            for (Book b : books.values()) {
                w.write(b.toLine());
                w.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving books: " + e.getMessage());
        }

        try (BufferedWriter w = new BufferedWriter(new FileWriter(MEMBERS_FILE))) {
            for (Member m : members.values()) {
                w.write(m.toLine());
                w.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving members: " + e.getMessage());
        }
    }

    public void loadData() {
        File bf = new File(BOOKS_FILE);
        if (bf.exists()) {
            try (BufferedReader r = new BufferedReader(new FileReader(bf))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    Book b = Book.fromLine(line);
                    books.put(b.getIsbn(), b);
                }
            } catch (IOException e) {
                System.out.println("Error loading books: " + e.getMessage());
            }
        }

        File mf = new File(MEMBERS_FILE);
        if (mf.exists()) {
            try (BufferedReader r = new BufferedReader(new FileReader(mf))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    Member m = Member.fromLine(line);
                    members.put(m.getId(), m);
                }
            } catch (IOException e) {
                System.out.println("Error loading members: " + e.getMessage());
            }
        }

        if (!books.isEmpty() || !members.isEmpty()) {
            System.out.println("Loaded " + books.size() + " book(s) and " + members.size() + " member(s) from disk.");
        }
    }
}

class ConsoleUI {
    private final Library library;
    private final Scanner sc = new Scanner(System.in);

    public ConsoleUI(Library library) {
        this.library = library;
    }

    public void run() {
        printBanner();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1": addBook(); break;
                case "2": viewAllBooks(); break;
                case "3": searchBooks(); break;
                case "4": removeBook(); break;
                case "5": addMember(); break;
                case "6": viewAllMembers(); break;
                case "7": issueBook(); break;
                case "8": returnBook(); break;
                case "9": library.saveData(); System.out.println("Data saved.\n"); break;
                case "0": running = false; break;
                default: System.out.println("Invalid choice. Please try again.\n");
            }
        }
    }

    private void printBanner() {
        System.out.println("=================================================");
        System.out.println("       LIBRARY MANAGEMENT SYSTEM (CLI)          ");
        System.out.println("=================================================");
    }

    private void printMenu() {
        System.out.println("---------------------------------------------");
        System.out.println(" 1. Add Book");
        System.out.println(" 2. View All Books");
        System.out.println(" 3. Search Books");
        System.out.println(" 4. Remove Book");
        System.out.println(" 5. Add Member");
        System.out.println(" 6. View All Members");
        System.out.println(" 7. Issue Book");
        System.out.println(" 8. Return Book");
        System.out.println(" 9. Save Data Now");
        System.out.println(" 0. Exit");
        System.out.print("Enter your choice: ");
    }

    private void addBook() {
        System.out.print("Enter ISBN: ");
        String isbn = sc.nextLine().trim();
        System.out.print("Enter Title: ");
        String title = sc.nextLine().trim();
        System.out.print("Enter Author: ");
        String author = sc.nextLine().trim();
        int copies = readInt("Enter number of copies: ");

        boolean isNew = library.addBook(isbn, title, author, copies);
        if (isNew) {
            System.out.println("Book added successfully.\n");
        } else {
            System.out.println("ISBN already exists -- added " + copies + " more copies to existing title.\n");
        }
    }

    private void viewAllBooks() {
        Collection<Book> all = library.getAllBooks();
        if (all.isEmpty()) {
            System.out.println("No books in the library yet.\n");
            return;
        }
        System.out.println("\n--- All Books (" + all.size() + ") ---");
        for (Book b : all) System.out.println(b);
        System.out.println();
    }

    private void searchBooks() {
        System.out.print("Enter search keyword (ISBN / title / author): ");
        String kw = sc.nextLine().trim();
        List<Book> results = library.searchBooks(kw);
        if (results.isEmpty()) {
            System.out.println("No matching books found.\n");
            return;
        }
        System.out.println("\n--- Search Results (" + results.size() + ") ---");
        for (Book b : results) System.out.println(b);
        System.out.println();
    }

    private void removeBook() {
        System.out.print("Enter ISBN of book to remove: ");
        String isbn = sc.nextLine().trim();
        boolean removed = library.removeBook(isbn);
        if (removed) {
            System.out.println("Book removed successfully.\n");
        } else {
            Book b = library.getBook(isbn);
            if (b == null) System.out.println("No book found with that ISBN.\n");
            else System.out.println("Cannot remove: " + (b.getTotalCopies() - b.getAvailableCopies())
                    + " copy(ies) still checked out.\n");
        }
    }

    private void addMember() {
        System.out.print("Enter Member ID: ");
        String id = sc.nextLine().trim();
        System.out.print("Enter Name: ");
        String name = sc.nextLine().trim();
        System.out.print("Enter Phone: ");
        String phone = sc.nextLine().trim();

        boolean added = library.addMember(id, name, phone);
        System.out.println(added ? "Member added successfully.\n" : "A member with that ID already exists.\n");
    }

    private void viewAllMembers() {
        Collection<Member> all = library.getAllMembers();
        if (all.isEmpty()) {
            System.out.println("No members registered yet.\n");
            return;
        }
        System.out.println("\n--- All Members (" + all.size() + ") ---");
        for (Member m : all) System.out.println(m);
        System.out.println();
    }

    private void issueBook() {
        System.out.print("Enter Member ID: ");
        String mid = sc.nextLine().trim();
        System.out.print("Enter Book ISBN: ");
        String isbn = sc.nextLine().trim();
        System.out.println(library.issueBook(mid, isbn) + "\n");
    }

    private void returnBook() {
        System.out.print("Enter Member ID: ");
        String mid = sc.nextLine().trim();
        System.out.print("Enter Book ISBN: ");
        String isbn = sc.nextLine().trim();
        System.out.println(library.returnBook(mid, isbn) + "\n");
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }
}
