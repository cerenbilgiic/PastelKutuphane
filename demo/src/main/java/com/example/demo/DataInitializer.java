package com.example.demo;

import com.example.demo.entity.User;
import com.example.demo.entity.Author;
import com.example.demo.entity.Book;
import com.example.demo.entity.Desk;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.AuthorRepository;
import com.example.demo.repository.BookRepository;
import com.example.demo.repository.DeskRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;
    private final DeskRepository deskRepository;

    public DataInitializer(UserRepository userRepository, AuthorRepository authorRepository, BookRepository bookRepository, DeskRepository deskRepository) {
        this.userRepository = userRepository;
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
        this.deskRepository = deskRepository;
    }

    @Override
    public void run(String... args) {
        
        if (userRepository.count() == 0) {

            
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(com.example.demo.config.PasswordUtil.hashPassword("admin123"));
            admin.setEmail("admin@isik.edu.tr");
            admin.setTcNo("10000000000");
            admin.setFirstName("Sistem");
            admin.setLastName("Yöneticisi");
            admin.setRole(User.Role.Admin);
            admin.setMaxAllowedBooks(10);
            userRepository.save(admin);

            
            User employee = new User();
            employee.setUsername("gorevli");
            employee.setPassword(com.example.demo.config.PasswordUtil.hashPassword("gorevli123"));
            employee.setEmail("kutuphane@gmail.com");
            employee.setTcNo("20000000000");
            employee.setFirstName("Ahmet");
            employee.setLastName("Yılmaz");
            employee.setRole(User.Role.Çalışan);
            employee.setMaxAllowedBooks(5);
            userRepository.save(employee);

            
            User student = new User();
            student.setUsername("sude");
            student.setPassword(com.example.demo.config.PasswordUtil.hashPassword("sude123"));
            student.setEmail("sude@gmail.com");
            student.setTcNo("30000000000");
            student.setFirstName("Sude Nur");
            student.setLastName("Sıkkar");
            student.setRole(User.Role.Kullanıcı);
            student.setMaxAllowedBooks(3); 
            userRepository.save(student);

            System.out.println("SİSTEM BİLGİSİ: Admin, Çalışan ve Öğrenci test hesapları başarıyla oluşturuldu!");
        }

        
        if (bookRepository.count() == 0) {
            Author author1 = new Author();
            author1.setAuthorName("George");
            author1.setAuthorSurname("Orwell");
            authorRepository.save(author1);

            Author author2 = new Author();
            author2.setAuthorName("Sabahattin");
            author2.setAuthorSurname("Ali");
            authorRepository.save(author2);

            Book book1 = new Book();
            book1.setName("1984");
            book1.setStock(5);
            book1.setAuthor(author1);
            book1.setPublisher("Can Yayınları");
            book1.setPublishDate("1949");
            book1.setSummary("George Orwell'ın kült eseri olan 1984, bireyselliğin yok edildiği, zihnin kontrol altına alındığı ve geçmişin sürekli yeniden yazıldığı baskıcı bir gözetim toplumunu konu alan distopik bir başyapıttır.");
            book1.setImageUrl("/1984.webp");
            bookRepository.save(book1);

            Book book2 = new Book();
            book2.setName("Hayvan Çiftliği");
            book2.setStock(3);
            book2.setAuthor(author1);
            book2.setPublisher("Can Yayınları");
            book2.setPublishDate("1945");
            book2.setSummary("Mecazi bir dille yazılmış bu roman, hayvanların kendilerini sömüren insanlara karşı başkaldırıp çiftliğin yönetimini ele geçirmesini ve sonrasında gelişen diktatörlük sürecini anlatır.");
            book2.setImageUrl("/hayvan-ciftligi.webp");
            bookRepository.save(book2);

            Book book3 = new Book();
            book3.setName("Kürk Mantolu Madonna");
            book3.setStock(4);
            book3.setAuthor(author2);
            book3.setPublisher("Yapı Kredi Yayınları");
            book3.setPublishDate("1943");
            book3.setSummary("Sabahattin Ali'nin bu ölümsüz romanı, içine kapanık Raif Efendi ile Maria Puder arasındaki derin ve melankolik aşkı konu edinirken insan ruhunun yalnızlığını sarsıcı bir şekilde anlatır.");
            book3.setImageUrl("/Kürk Mantolu Madonna.jpg");
            bookRepository.save(book3);

            System.out.println("SİSTEM BİLGİSİ: Örnek yazar ve kitaplar başarıyla veritabanına eklendi!");
        } else {
            
            bookRepository.findAll().forEach(b -> {
                boolean updated = false;
                if (b.getName().equalsIgnoreCase("1984") && (b.getImageUrl() == null || b.getImageUrl().contains("amazon.com") || b.getImageUrl().isEmpty())) {
                    b.setImageUrl("/1984.webp");
                    updated = true;
                } else if (b.getName().equalsIgnoreCase("Hayvan Çiftliği") && (b.getImageUrl() == null || b.getImageUrl().contains("amazon.com") || b.getImageUrl().isEmpty())) {
                    b.setImageUrl("/hayvan-ciftligi.webp");
                    updated = true;
                } else if (b.getName().equalsIgnoreCase("Kürk Mantolu Madonna") && (b.getImageUrl() == null || b.getImageUrl().contains("amazon.com") || b.getImageUrl().isEmpty())) {
                    b.setImageUrl("/Kürk Mantolu Madonna.jpg");
                    updated = true;
                }
                if (updated) {
                    bookRepository.save(b);
                }
            });
        }

        
        if (deskRepository.count() == 0) {
            Desk desk1 = new Desk();
            desk1.setName("Masa 1");
            desk1.setCapacity(2);
            desk1.setLocation("Sessiz Salon");
            desk1.setDescription("Lamba ve çift priz mevcuttur.");
            deskRepository.save(desk1);

            Desk desk2 = new Desk();
            desk2.setName("Masa 2");
            desk2.setCapacity(4);
            desk2.setLocation("Grup Odası A");
            desk2.setDescription("Beyaz tahta mevcuttur.");
            deskRepository.save(desk2);

            Desk desk3 = new Desk();
            desk3.setName("Masa 3");
            desk3.setCapacity(1);
            desk3.setLocation("Pencere Kenarı");
            desk3.setDescription("Manzaralı ve tekli priz mevcuttur.");
            deskRepository.save(desk3);

            Desk desk4 = new Desk();
            desk4.setName("Masa 4");
            desk4.setCapacity(6);
            desk4.setLocation("Toplantı Salonu");
            desk4.setDescription("Grup çalışmaları için uygun, büyük masa.");
            deskRepository.save(desk4);

            System.out.println("SİSTEM BİLGİSİ: Örnek masalar başarıyla veritabanına eklendi!");
        }
    }
}