USE smart_library;
SET NAMES utf8mb4;

INSERT INTO books (isbn, title, author, category, publisher, publish_year, shelf_location, description) VALUES
('9780135957059', 'The Pragmatic Programmer', 'David Thomas, Andrew Hunt', 'Yazılım Mühendisliği', 'Addison-Wesley', 2019, 'A-104', 'Modern yazılım geliştirme ustalığı, temiz mimari ve sürdürülebilir mühendislik pratikleri.'),
('9781449373320', 'Designing Data-Intensive Applications', 'Martin Kleppmann', 'Veritabanı', 'O''Reilly Media', 2017, 'B-105', 'Dağıtık veri sistemleri, ölçeklenebilirlik, replikasyon ve işlem güvenilirliği üzerine temel başvuru kaynağı.'),
('9780134757599', 'Refactoring', 'Martin Fowler', 'Yazılım Mühendisliği', 'Addison-Wesley', 2018, 'A-105', 'Mevcut kodun davranışını bozmadan tasarımını sistematik olarak iyileştirme yöntemleri.'),
('9781098125974', 'Hands-On Machine Learning', 'Aurélien Géron', 'Yapay Zeka', 'O''Reilly Media', 2022, 'B-206', 'Scikit-Learn, Keras ve TensorFlow ile uygulamalı makine öğrenmesi ve derin öğrenme rehberi.'),
('9789750718533', '1984', 'George Orwell', 'Dünya Klasikleri', 'Can Yayınları', 2019, 'C-102', 'Totaliter gözetim toplumu, hakikat ve bireysel özgürlük üzerine distopik başyapıt.'),
('9789750738616', 'Dönüşüm', 'Franz Kafka', 'Dünya Klasikleri', 'İş Bankası Kültür Yayınları', 2018, 'C-103', 'Gregor Samsa''nın dönüşümü üzerinden yabancılaşma ve modern insanın dramı.'),
('9786053754794', 'Dune', 'Frank Herbert', 'Bilim Kurgu', 'İthaki Yayınları', 2015, 'E-101', 'Arrakis gezegeni, baharat mücadelesi, siyaset ve ekoloji üzerine bilim kurgunun efsanevi destanı.'),
('9786053757818', 'Vakıf (Foundation)', 'Isaac Asimov', 'Bilim Kurgu', 'İthaki Yayınları', 2018, 'E-102', 'Galaktik İmparatorluğun çöküşünü psikotarih bilimiyle aşmaya çalışan Vakıf''ın yüzyıllara yayılan öyküsü.'),
('9789750802942', 'İnce Memed 1', 'Yaşar Kemal', 'Türk Edebiyatı', 'Yapı Kredi Yayınları', 2017, 'C-205', 'Çukurova''nın doğası ve adalet arayışı ekseninde Türk edebiyatının evrensel başyapıtı.'),
('9789750719387', 'Simyacı', 'Paulo Coelho', 'Felsefe & Roman', 'Can Yayınları', 2019, 'F-101', 'Endülüslü çoban Santiago''nun kendi kişisel menkıbesini arama yolculuğu.'),
('9786059800440', 'Hızlı ve Yavaş Düşünme', 'Daniel Kahneman', 'Psikoloji', 'Varlık Yayınları', 2016, 'F-201', 'İnsan zihninin iki karar alma sistemi, bilişsel önyargılar ve sezgisel yargılar üzerine Nobel ödüllü çalışma.'),
('9789750507106', 'Atomik Alışkanlıklar', 'James Clear', 'Kişisel Gelişim', 'Pegasus Yayınları', 2020, 'F-202', 'Küçük günlük değişimlerin bileşik etkisiyle kalıcı alışkanlıklar oluşturma bilimi.')
AS src
ON DUPLICATE KEY UPDATE
    title = src.title,
    author = src.author,
    category = src.category,
    publisher = src.publisher,
    publish_year = src.publish_year,
    shelf_location = src.shelf_location,
    description = src.description;

INSERT INTO book_copies (book_id, barcode, status, condition_note)
SELECT src.book_id, src.barcode, src.status, src.condition_note
FROM (
    SELECT id AS book_id, 'LIB-0028' AS barcode, 'AVAILABLE' AS status, 'Yeni cilt' AS condition_note FROM books WHERE isbn = '9780135957059'
    UNION ALL
    SELECT id, 'LIB-0029', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9780135957059'
    UNION ALL
    SELECT id, 'LIB-0030', 'AVAILABLE', 'Yeni baskı' FROM books WHERE isbn = '9781449373320'
    UNION ALL
    SELECT id, 'LIB-0031', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9781449373320'
    UNION ALL
    SELECT id, 'LIB-0032', 'AVAILABLE', 'Yeni cilt' FROM books WHERE isbn = '9780134757599'
    UNION ALL
    SELECT id, 'LIB-0033', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9780134757599'
    UNION ALL
    SELECT id, 'LIB-0034', 'AVAILABLE', 'Renkli baskı' FROM books WHERE isbn = '9781098125974'
    UNION ALL
    SELECT id, 'LIB-0035', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9781098125974'
    UNION ALL
    SELECT id, 'LIB-0036', 'AVAILABLE', 'Yeni cilt' FROM books WHERE isbn = '9789750718533'
    UNION ALL
    SELECT id, 'LIB-0037', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9789750718533'
    UNION ALL
    SELECT id, 'LIB-0038', 'AVAILABLE', 'Ek kopya' FROM books WHERE isbn = '9789750718533'
    UNION ALL
    SELECT id, 'LIB-0039', 'AVAILABLE', 'Yeni cilt' FROM books WHERE isbn = '9789750738616'
    UNION ALL
    SELECT id, 'LIB-0040', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9789750738616'
    UNION ALL
    SELECT id, 'LIB-0041', 'AVAILABLE', 'Ciltli özel baskı' FROM books WHERE isbn = '9786053754794'
    UNION ALL
    SELECT id, 'LIB-0042', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9786053754794'
    UNION ALL
    SELECT id, 'LIB-0043', 'AVAILABLE', 'Yeni cilt' FROM books WHERE isbn = '9786053757818'
    UNION ALL
    SELECT id, 'LIB-0044', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9786053757818'
    UNION ALL
    SELECT id, 'LIB-0045', 'AVAILABLE', 'Yeni baskı' FROM books WHERE isbn = '9789750802942'
    UNION ALL
    SELECT id, 'LIB-0046', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9789750802942'
    UNION ALL
    SELECT id, 'LIB-0047', 'AVAILABLE', 'Yeni cilt' FROM books WHERE isbn = '9789750719387'
    UNION ALL
    SELECT id, 'LIB-0048', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9789750719387'
    UNION ALL
    SELECT id, 'LIB-0049', 'AVAILABLE', 'Yeni baskı' FROM books WHERE isbn = '9786059800440'
    UNION ALL
    SELECT id, 'LIB-0050', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9786059800440'
    UNION ALL
    SELECT id, 'LIB-0051', 'AVAILABLE', 'Yeni cilt' FROM books WHERE isbn = '9789750507106'
    UNION ALL
    SELECT id, 'LIB-0052', 'AVAILABLE', 'İyi durumda' FROM books WHERE isbn = '9789750507106'
) AS src
ON DUPLICATE KEY UPDATE
    condition_note = src.condition_note;
