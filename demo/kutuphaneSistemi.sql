-- ==========================================
-- PASTEL KÜTÜPHANE YÖNETİM SİSTEMİ SQL DOSYASI
-- ==========================================

-- 1. Veritabanı Oluşturma ve Seçme
CREATE DATABASE IF NOT EXISTS `kutuphaneSistemi` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `kutuphaneSistemi`;

-- 2. Yazar Tablosu (authors)
CREATE TABLE IF NOT EXISTS `authors` (
    `id` BIGINT AUTO_INCREMENT,
    `author_name` VARCHAR(255) DEFAULT NULL,
    `author_surname` VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Kategori Tablosu (categories)
CREATE TABLE IF NOT EXISTS `categories` (
    `id` BIGINT AUTO_INCREMENT,
    `category_name` VARCHAR(255) DEFAULT NULL,
    `description` VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Kullanıcı Tablosu (users)
CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT AUTO_INCREMENT,
    `username` VARCHAR(255) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    `email` VARCHAR(255) NOT NULL UNIQUE,
    `tc_no` VARCHAR(11) NOT NULL UNIQUE,
    `first_name` VARCHAR(255) DEFAULT NULL,
    `last_name` VARCHAR(255) DEFAULT NULL,
    `role` VARCHAR(50) NOT NULL, -- 'Admin', 'Çalışan', 'Kullanıcı'
    `max_allowed_books` INT NOT NULL DEFAULT 5,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. Kitap Tablosu (books)
CREATE TABLE IF NOT EXISTS `books` (
    `id` BIGINT AUTO_INCREMENT,
    `name` VARCHAR(255) NOT NULL,
    `isbn` VARCHAR(255) DEFAULT NULL,
    `stock` INT NOT NULL DEFAULT 0,
    `publisher` VARCHAR(255) DEFAULT NULL,
    `publish_date` VARCHAR(255) DEFAULT NULL,
    `summary` TEXT DEFAULT NULL,
    `image_url` VARCHAR(255) DEFAULT NULL,
    `author_id` BIGINT DEFAULT NULL,
    `category_id` BIGINT DEFAULT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_books_author` FOREIGN KEY (`author_id`) REFERENCES `authors` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_books_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. Ödünç Alma Tablosu (loans)
CREATE TABLE IF NOT EXISTS `loans` (
    `id` BIGINT AUTO_INCREMENT,
    `loan_date` DATE DEFAULT NULL,
    `due_date` DATE DEFAULT NULL,
    `return_date` DATE DEFAULT NULL,
    `status` VARCHAR(50) NOT NULL DEFAULT 'Beklemede', -- 'Beklemede', 'Ödünç_Verildi', 'İade_Bekleniyor', 'İade_Edildi', 'Reddedildi'
    `rejection_reason` VARCHAR(255) DEFAULT NULL,
    `processed_by` VARCHAR(255) DEFAULT NULL,
    `user_id` BIGINT DEFAULT NULL,
    `book_id` BIGINT DEFAULT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_loans_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_loans_book` FOREIGN KEY (`book_id`) REFERENCES `books` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. Masa Tablosu (desks)
CREATE TABLE IF NOT EXISTS `desks` (
    `id` BIGINT AUTO_INCREMENT,
    `name` VARCHAR(255) NOT NULL UNIQUE,
    `capacity` INT NOT NULL,
    `location` VARCHAR(255) DEFAULT NULL,
    `description` VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. Masa Rezervasyonları Tablosu (desk_reservations)
CREATE TABLE IF NOT EXISTS `desk_reservations` (
    `id` BIGINT AUTO_INCREMENT,
    `user_id` BIGINT DEFAULT NULL,
    `desk_id` BIGINT DEFAULT NULL,
    `reservation_date` DATE DEFAULT NULL,
    `start_time` VARCHAR(50) DEFAULT NULL,
    `end_time` VARCHAR(50) DEFAULT NULL,
    `use_count` INT NOT NULL DEFAULT 1,
    `status` VARCHAR(50) NOT NULL DEFAULT 'Beklemede', -- 'Beklemede', 'Onaylandı', 'Reddedildi', 'İptal_Edildi'
    `attendance_status` VARCHAR(50) NOT NULL DEFAULT 'Belirtilmedi', -- 'Belirtilmedi', 'Geldi', 'Gelmedi'
    `rejection_reason` VARCHAR(255) DEFAULT NULL,
    `processed_by` VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_reservations_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_reservations_desk` FOREIGN KEY (`desk_id`) REFERENCES `desks` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 9. Cezalar Tablosu (fines)
CREATE TABLE IF NOT EXISTS `fines` (
    `id` BIGINT AUTO_INCREMENT,
    `amount` DECIMAL(38, 2) DEFAULT NULL,
    `is_paid` BOOLEAN NOT NULL DEFAULT FALSE,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `loan_id` BIGINT DEFAULT NULL,
    `desk_reservation_id` BIGINT DEFAULT NULL,
    `user_id` BIGINT DEFAULT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_fines_loan` FOREIGN KEY (`loan_id`) REFERENCES `loans` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_fines_desk_reservation` FOREIGN KEY (`desk_reservation_id`) REFERENCES `desk_reservations` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_fines_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ==========================================
-- TEST VE BAŞLANGIÇ VERİLERİNİN EKLENMESİ (DML)
-- ==========================================

-- Test Kullanıcıları
INSERT INTO `users` (`username`, `password`, `email`, `tc_no`, `first_name`, `last_name`, `role`, `max_allowed_books`) VALUES
('admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'admin@isik.edu.tr', '11111111111', 'Sistem', 'Yöneticisi', 'Admin', 10),
('gorevli', '0d882d7a5ed285a5f4b8e4998822319b4fa73e73f97485ded40ba2b37b67e99d', 'kutuphane@gmail.com', '22222222222', 'Ahmet', 'Yılmaz', 'Çalışan', 5),
('sude', '09e15377fac357b842a29e9f64046e35527fb8972842da19c368aee73b70c3db', 'sude@gmail.com', '33333333333', 'Sude Nur', 'Sıkkar', 'Kullanıcı', 3)
ON DUPLICATE KEY UPDATE `password`=VALUES(`password`);

-- Örnek Yazarlar
INSERT INTO `authors` (`id`, `author_name`, `author_surname`) VALUES
(1, 'Reşat Nuri', 'Güntekin'),
(2, 'George', 'Orwell'),
(3, 'Sabahattin', 'Ali')
ON DUPLICATE KEY UPDATE `id`=`id`;

-- Örnek Kategoriler
INSERT INTO `categories` (`id`, `category_name`, `description`) VALUES
(1, 'Roman', 'Edebi kurgusal yapıtlar'),
(2, 'Klasik', 'Eski ve kalıcı dünya klasikleri')
ON DUPLICATE KEY UPDATE `id`=`id`;

-- Örnek Kitaplar
INSERT INTO `books` (`id`, `name`, `isbn`, `stock`, `publisher`, `publish_date`, `summary`, `image_url`, `author_id`, `category_id`) VALUES
(1, 'Çalıkuşu', '9789751000001', 5, 'İnkılap Kitabevi', '1922', 'Çalıkuşu romanı, İstanbullu köklü bir ailenin kızı olan Feride\'nin genç kızlığa adım atışından itibaren başından geçen maceraları anlatır.', '', 1, 1),
(2, '1984', '9789750718532', 3, 'Can Yayınları', '1949', 'Okyanusya adlı totaliter bir ülkede geçen hikayede bireyselliğin yok edildiği bir toplum düzeni konu alınır.', '', 2, 2),
(3, 'Kürk Mantolu Madonna', '9789753631624', 4, 'Yapı Kredi Yayınları', '1943', 'Raif Efendi\'nin gençlik yıllarında Almanya\'da Maria Puder adındaki bir ressamla yaşadığı dramatik aşk hikayesi.', '', 3, 1)
ON DUPLICATE KEY UPDATE `id`=`id`;

-- Örnek Masalar
INSERT INTO `desks` (`id`, `name`, `capacity`, `location`, `description`) VALUES
(1, 'Masa 1', 2, 'Sessiz Salon', 'Priz ve gece lambası mevcut'),
(2, 'Grup Çalışma Odası A', 6, 'Grup Odaları', 'Büyük ekran ve tahta mevcut'),
(3, 'Balkon Masa 4', 1, 'Dış Teras', 'Manzaralı tek kişilik masa')
ON DUPLICATE KEY UPDATE `id`=`id`;
