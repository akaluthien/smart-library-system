USE smart_library;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE workspace_bookings;
TRUNCATE TABLE workspaces;
TRUNCATE TABLE penalties;
TRUNCATE TABLE waitlist;
TRUNCATE TABLE loans;
TRUNCATE TABLE book_copies;
TRUNCATE TABLE books;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO users (id, full_name, email, password_hash, role, member_no, phone, is_active) VALUES
(1, 'Dr. Selim Aksoy', 'admin@kutuphane.edu', 'pbkdf2$65536$EN4Ag0xzvHPUA+AF6j7qOw==$cvJfXAiedN/NLkPriqyJEy1lKr/SIA342e2iJJo6G5U=', 'ADMIN', 'ADM-001', '0532 100 0001', TRUE),
(2, 'Ayşe Yılmaz', 'ayse.yilmaz@kutuphane.edu', 'pbkdf2$65536$pas2oNBzaOw22YqpyMQeFw==$gPK+V/tDoNqIdTBv480qGmzQNov0Wth7Vm2mJmBg43I=', 'MEMBER', 'UYE-2026-001', '0533 211 4501', TRUE),
(3, 'Mehmet Demir', 'mehmet.demir@kutuphane.edu', 'pbkdf2$65536$2bu0GZwwEa5CmNn/Jg6hqA==$5ORWqhZ7G/QGaBtyEY1G0Wdo9N3YOiSSebZqknOyW70=', 'MEMBER', 'UYE-2026-002', '0534 322 7812', TRUE),
(4, 'Zeynep Kaya', 'zeynep.kaya@kutuphane.edu', 'pbkdf2$65536$FqRnBGzAppjOXwABQkfUZw==$8/o5pmxz9Rr6pKcbHSgtF7P1NS17IQPWJZlIyX0jbIY=', 'MEMBER', 'UYE-2026-003', '0535 433 9023', TRUE),
(5, 'Can Öztürk', 'can.ozturk@kutuphane.edu', 'pbkdf2$65536$q1x6yomiZQLMS4fqSxRBAw==$niGdplAEZ/umFUHb84B7YaxZaun59FSgQ+1w3FEKwF8=', 'MEMBER', 'UYE-2026-004', '0536 544 1234', TRUE);

INSERT INTO books (id, isbn, title, author, category, publisher, publish_year, shelf_location, description) VALUES
(1,  '9780132350884', 'Clean Code', 'Robert C. Martin', 'Yazılım Mühendisliği', 'Prentice Hall', 2008, 'A-101', 'Temiz, sürdürülebilir ve okunabilir kod yazma ilkeleri üzerine klasik başvuru kitabı.'),
(2,  '9780201633610', 'Design Patterns', 'Erich Gamma, Richard Helm', 'Yazılım Mühendisliği', 'Addison-Wesley', 1994, 'A-102', 'Nesne yönelimli yazılım tasarımında 23 temel tasarım deseni.'),
(3,  '9780134685991', 'Effective Java', 'Joshua Bloch', 'Programlama', 'Addison-Wesley', 2018, 'A-103', 'Java dilinde en iyi pratikler ve güvenli tasarım kalıpları.'),
(4,  '9780262046305', 'Introduction to Algorithms', 'Thomas H. Cormen', 'Algoritmalar', 'MIT Press', 2022, 'A-201', 'Veri yapıları ve algoritmalar için kapsamlı akademik kaynak.'),
(5,  '9780078022159', 'Veritabanı Yönetim Sistemleri', 'Abraham Silberschatz', 'Veritabanı', 'McGraw-Hill', 2019, 'B-104', 'İlişkisel veritabanı tasarımı, SQL, transaction ve eşzamanlılık yönetimi.'),
(6,  '9780134610993', 'Yapay Zeka: Modern Bir Yaklaşım', 'Stuart Russell, Peter Norvig', 'Yapay Zeka', 'Pearson', 2020, 'B-205', 'Arama algoritmaları, makine öğrenmesi ve akıllı etmen mimarileri.'),
(7,  '9789750738609', 'Suç ve Ceza', 'Fyodor Dostoyevski', 'Dünya Klasikleri', 'İş Bankası Kültür Yayınları', 2018, 'C-101', 'İnsan psikolojisi, vicdan ve ahlak üzerine dünya edebiyatının başyapıtı.'),
(8,  '9789753638029', 'Kürk Mantolu Madonna', 'Sabahattin Ali', 'Türk Edebiyatı', 'Yapı Kredi Yayınları', 2019, 'C-202', 'Raif Efendi ve Maria Puder''in unutulmaz aşk ve yalnızlık hikayesi.'),
(9,  '9789754700114', 'Tutunamayanlar', 'Oğuz Atay', 'Türk Edebiyatı', 'İletişim Yayınları', 2020, 'C-203', 'Modern Türk edebiyatının en önemli postmodern romanlarından biri.'),
(10, '9789759955762', 'Saatleri Ayarlama Enstitüsü', 'Ahmet Hamdi Tanpınar', 'Türk Edebiyatı', 'Dergah Yayınları', 2017, 'C-204', 'Doğu-Batı sentezi ve modernleşme üzerine ironik başyapıt.'),
(11, '9786054729593', 'Sapiens', 'Yuval Noah Harari', 'Tarih & Bilim', 'Kolektif Kitap', 2015, 'D-101', 'İnsan türünün bilişsel, tarımsal ve bilimsel devrimler tarihi.'),
(12, '9789752107557', 'Kozmos', 'Carl Sagan', 'Tarih & Bilim', 'Altın Kitaplar', 2016, 'D-102', 'Evrenin kökeni, yıldızlar ve bilimsel keşif yolculuğu.'),
(13, '9780135957059', 'The Pragmatic Programmer', 'David Thomas, Andrew Hunt', 'Yazılım Mühendisliği', 'Addison-Wesley', 2019, 'A-104', 'Modern yazılım geliştirme ustalığı, temiz mimari ve sürdürülebilir mühendislik pratikleri.'),
(14, '9781449373320', 'Designing Data-Intensive Applications', 'Martin Kleppmann', 'Veritabanı', 'O''Reilly Media', 2017, 'B-105', 'Dağıtık veri sistemleri, ölçeklenebilirlik, replikasyon ve işlem güvenilirliği üzerine temel başvuru kaynağı.'),
(15, '9780134757599', 'Refactoring', 'Martin Fowler', 'Yazılım Mühendisliği', 'Addison-Wesley', 2018, 'A-105', 'Mevcut kodun davranışını bozmadan tasarımını sistematik olarak iyileştirme yöntemleri.'),
(16, '9781098125974', 'Hands-On Machine Learning', 'Aurélien Géron', 'Yapay Zeka', 'O''Reilly Media', 2022, 'B-206', 'Scikit-Learn, Keras ve TensorFlow ile uygulamalı makine öğrenmesi ve derin öğrenme rehberi.'),
(17, '9789750718533', '1984', 'George Orwell', 'Dünya Klasikleri', 'Can Yayınları', 2019, 'C-102', 'Totaliter gözetim toplumu, hakikat ve bireysel özgürlük üzerine distopik başyapıt.'),
(18, '9789750738616', 'Dönüşüm', 'Franz Kafka', 'Dünya Klasikleri', 'İş Bankası Kültür Yayınları', 2018, 'C-103', 'Gregor Samsa''nın dönüşümü üzerinden yabancılaşma ve modern insanın dramı.'),
(19, '9786053754794', 'Dune', 'Frank Herbert', 'Bilim Kurgu', 'İthaki Yayınları', 2015, 'E-101', 'Arrakis gezegeni, baharat mücadelesi, siyaset ve ekoloji üzerine bilim kurgunun efsanevi destanı.'),
(20, '9786053757818', 'Vakıf (Foundation)', 'Isaac Asimov', 'Bilim Kurgu', 'İthaki Yayınları', 2018, 'E-102', 'Galaktik İmparatorluğun çöküşünü psikotarih bilimiyle aşmaya çalışan Vakıf''ın yüzyıllara yayılan öyküsü.'),
(21, '9789750802942', 'İnce Memed 1', 'Yaşar Kemal', 'Türk Edebiyatı', 'Yapı Kredi Yayınları', 2017, 'C-205', 'Çukurova''nın doğası ve adalet arayışı ekseninde Türk edebiyatının evrensel başyapıtı.'),
(22, '9789750719387', 'Simyacı', 'Paulo Coelho', 'Felsefe & Roman', 'Can Yayınları', 2019, 'F-101', 'Endülüslü çoban Santiago''nun kendi kişisel menkıbesini arama yolculuğu.'),
(23, '9786059800440', 'Hızlı ve Yavaş Düşünme', 'Daniel Kahneman', 'Psikoloji', 'Varlık Yayınları', 2016, 'F-201', 'İnsan zihninin iki karar alma sistemi, bilişsel önyargılar ve sezgisel yargılar üzerine Nobel ödüllü çalışma.'),
(24, '9789750507106', 'Atomik Alışkanlıklar', 'James Clear', 'Kişisel Gelişim', 'Pegasus Yayınları', 2020, 'F-202', 'Küçük günlük değişimlerin bileşik etkisiyle kalıcı alışkanlıklar oluşturma bilimi.');

INSERT INTO book_copies (id, book_id, barcode, status, condition_note) VALUES
(1,  1,  'LIB-0001', 'LOANED',    'İyi durumda'),
(2,  1,  'LIB-0002', 'AVAILABLE', 'Yeni cilt'),
(3,  1,  'LIB-0003', 'AVAILABLE', 'İyi durumda'),
(4,  2,  'LIB-0004', 'LOANED',    'Kapak hafif yıpranmış'),
(5,  2,  'LIB-0005', 'LOANED',    'İyi durumda'),
(6,  3,  'LIB-0006', 'AVAILABLE', 'Yeni baskı'),
(7,  3,  'LIB-0007', 'AVAILABLE', 'İyi durumda'),
(8,  4,  'LIB-0008', 'LOANED',    'Ciltli kopya'),
(9,  4,  'LIB-0009', 'AVAILABLE', 'İyi durumda'),
(10, 5,  'LIB-0010', 'AVAILABLE', 'İyi durumda'),
(11, 5,  'LIB-0011', 'MAINTENANCE', 'Sayfa onarımı yapılıyor'),
(12, 6,  'LIB-0012', 'AVAILABLE', 'Yeni'),
(13, 6,  'LIB-0013', 'AVAILABLE', 'İyi durumda'),
(14, 7,  'LIB-0014', 'AVAILABLE', 'İyi durumda'),
(15, 7,  'LIB-0015', 'AVAILABLE', 'İyi durumda'),
(16, 8,  'LIB-0016', 'LOANED',    'İyi durumda'),
(17, 8,  'LIB-0017', 'AVAILABLE', 'İyi durumda'),
(18, 9,  'LIB-0018', 'LOANED',    'İyi durumda'),
(19, 9,  'LIB-0019', 'LOANED',    'İyi durumda'),
(20, 10, 'LIB-0020', 'AVAILABLE', 'İyi durumda'),
(21, 10, 'LIB-0021', 'AVAILABLE', 'İyi durumda'),
(22, 11, 'LIB-0022', 'AVAILABLE', 'İyi durumda'),
(23, 11, 'LIB-0023', 'AVAILABLE', 'Yeni'),
(24, 11, 'LIB-0024', 'AVAILABLE', 'İyi durumda'),
(25, 12, 'LIB-0025', 'AVAILABLE', 'İyi durumda'),
(26, 12, 'LIB-0026', 'AVAILABLE', 'İyi durumda'),
(27, 1,  'LIB-0027', 'AVAILABLE', 'Ek kopya'),
(28, 13, 'LIB-0028', 'AVAILABLE', 'Yeni cilt'),
(29, 13, 'LIB-0029', 'AVAILABLE', 'İyi durumda'),
(30, 14, 'LIB-0030', 'AVAILABLE', 'Yeni baskı'),
(31, 14, 'LIB-0031', 'AVAILABLE', 'İyi durumda'),
(32, 15, 'LIB-0032', 'AVAILABLE', 'Yeni cilt'),
(33, 15, 'LIB-0033', 'AVAILABLE', 'İyi durumda'),
(34, 16, 'LIB-0034', 'AVAILABLE', 'Renkli baskı'),
(35, 16, 'LIB-0035', 'AVAILABLE', 'İyi durumda'),
(36, 17, 'LIB-0036', 'AVAILABLE', 'Yeni cilt'),
(37, 17, 'LIB-0037', 'AVAILABLE', 'İyi durumda'),
(38, 17, 'LIB-0038', 'AVAILABLE', 'Ek kopya'),
(39, 18, 'LIB-0039', 'AVAILABLE', 'Yeni cilt'),
(40, 18, 'LIB-0040', 'AVAILABLE', 'İyi durumda'),
(41, 19, 'LIB-0041', 'AVAILABLE', 'Ciltli özel baskı'),
(42, 19, 'LIB-0042', 'AVAILABLE', 'İyi durumda'),
(43, 20, 'LIB-0043', 'AVAILABLE', 'Yeni cilt'),
(44, 20, 'LIB-0044', 'AVAILABLE', 'İyi durumda'),
(45, 21, 'LIB-0045', 'AVAILABLE', 'Yeni baskı'),
(46, 21, 'LIB-0046', 'AVAILABLE', 'İyi durumda'),
(47, 22, 'LIB-0047', 'AVAILABLE', 'Yeni cilt'),
(48, 22, 'LIB-0048', 'AVAILABLE', 'İyi durumda'),
(49, 23, 'LIB-0049', 'AVAILABLE', 'Yeni baskı'),
(50, 23, 'LIB-0050', 'AVAILABLE', 'İyi durumda'),
(51, 24, 'LIB-0051', 'AVAILABLE', 'Yeni cilt'),
(52, 24, 'LIB-0052', 'AVAILABLE', 'İyi durumda');

INSERT INTO loans (id, copy_id, user_id, loan_date, due_date, return_date, status, approved_by, notes) VALUES
(1, 1,  2, DATE_SUB(NOW(), INTERVAL 3 DAY),  DATE_ADD(NOW(), INTERVAL 11 DAY), NULL, 'ACTIVE', 1, 'Normal ödünç'),
(2, 4,  3, DATE_SUB(NOW(), INTERVAL 4 DAY),  DATE_ADD(NOW(), INTERVAL 10 DAY), NULL, 'ACTIVE', 1, 'Normal ödünç'),
(3, 18, 4, DATE_SUB(NOW(), INTERVAL 2 DAY),  DATE_ADD(NOW(), INTERVAL 12 DAY), NULL, 'ACTIVE', 1, 'Normal ödünç'),

(4, 5,  4, DATE_SUB(NOW(), INTERVAL 19 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY),  NULL, 'OVERDUE', 1, '5 gün gecikmiş ödünç'),
(5, 8,  5, DATE_SUB(NOW(), INTERVAL 23 DAY), DATE_SUB(NOW(), INTERVAL 9 DAY),  NULL, 'OVERDUE', 1, '9 gün gecikmiş ödünç'),
(6, 16, 5, DATE_SUB(NOW(), INTERVAL 16 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY),  NULL, 'OVERDUE', 1, '2 gün gecikmiş ödünç'),
(7, 19, 3, DATE_SUB(NOW(), INTERVAL 6 DAY),  DATE_ADD(NOW(), INTERVAL 8 DAY),  NULL, 'ACTIVE',  1, 'Normal ödünç'),

(8,  2,  3, DATE_SUB(NOW(), INTERVAL 40 DAY), DATE_SUB(NOW(), INTERVAL 26 DAY), DATE_SUB(NOW(), INTERVAL 28 DAY), 'RETURNED', 1, 'Zamanında iade'),
(9,  3,  4, DATE_SUB(NOW(), INTERVAL 35 DAY), DATE_SUB(NOW(), INTERVAL 21 DAY), DATE_SUB(NOW(), INTERVAL 22 DAY), 'RETURNED', 1, 'Zamanında iade'),
(10, 6,  2, DATE_SUB(NOW(), INTERVAL 32 DAY), DATE_SUB(NOW(), INTERVAL 18 DAY), DATE_SUB(NOW(), INTERVAL 15 DAY), 'RETURNED', 1, '3 gün gecikmeli iade'),
(11, 22, 2, DATE_SUB(NOW(), INTERVAL 28 DAY), DATE_SUB(NOW(), INTERVAL 14 DAY), DATE_SUB(NOW(), INTERVAL 16 DAY), 'RETURNED', 1, 'Zamanında iade'),
(12, 23, 5, DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY),  DATE_SUB(NOW(), INTERVAL 8 DAY),  'RETURNED', 1, 'Zamanında iade'),
(13, 14, 3, DATE_SUB(NOW(), INTERVAL 25 DAY), DATE_SUB(NOW(), INTERVAL 11 DAY), DATE_SUB(NOW(), INTERVAL 12 DAY), 'RETURNED', 1, 'Zamanında iade');

INSERT INTO waitlist (id, book_id, user_id, requested_at, status) VALUES
(1, 2, 2, DATE_SUB(NOW(), INTERVAL 2 DAY), 'WAITING'),
(2, 9, 2, DATE_SUB(NOW(), INTERVAL 1 DAY), 'WAITING'),
(3, 2, 5, DATE_SUB(NOW(), INTERVAL 12 HOUR), 'WAITING');

INSERT INTO penalties (id, loan_id, user_id, overdue_days, daily_rate, amount, status, calculated_at, paid_at, collected_by) VALUES
(1, 4, 4, 5, 5.00, 25.00, 'UNPAID', NOW(), NULL, NULL),
(2, 5, 5, 9, 5.00, 45.00, 'UNPAID', NOW(), NULL, NULL),
(3, 6, 5, 2, 5.00, 10.00, 'UNPAID', NOW(), NULL, NULL),
(4, 10, 2, 3, 5.00, 15.00, 'PAID', DATE_SUB(NOW(), INTERVAL 15 DAY), DATE_SUB(NOW(), INTERVAL 14 DAY), 1);

INSERT INTO workspaces (id, code, name, type, floor, capacity, has_power_outlet, has_whiteboard, status, description) VALUES
(1,  'PM-01', 'Prizli Çalışma Masası 1', 'POWER_DESK', '1. Kat - Doğu', 1, TRUE,  FALSE, 'ACTIVE',      'Çift priz ve USB-C şarj noktalı bireysel çalışma masası'),
(2,  'PM-02', 'Prizli Çalışma Masası 2', 'POWER_DESK', '1. Kat - Doğu', 1, TRUE,  FALSE, 'ACTIVE',      'Pencere kenarı, yüksek hızlı prizli masa'),
(3,  'PM-03', 'Prizli Çalışma Masası 3', 'POWER_DESK', '1. Kat - Batı', 1, TRUE,  FALSE, 'ACTIVE',      'Ergonomik koltuklu prizli masa'),
(4,  'PM-04', 'Prizli Çalışma Masası 4', 'POWER_DESK', '1. Kat - Batı', 1, TRUE,  FALSE, 'ACTIVE',      'Aydınlatmalı bireysel masa'),
(5,  'PM-05', 'Prizli Çalışma Masası 5', 'POWER_DESK', '1. Kat - Batı', 1, TRUE,  FALSE, 'MAINTENANCE', 'Elektrik prizi bakım çalışması nedeniyle geçici kapalı'),
(6,  'SM-01', 'Sessiz Çalışma Masası 1', 'QUIET_DESK', '2. Kat - Sessiz Alan', 1, FALSE, FALSE, 'ACTIVE', 'Tam sessizlik kuralına tabi odaklanma masası'),
(7,  'SM-02', 'Sessiz Çalışma Masası 2', 'QUIET_DESK', '2. Kat - Sessiz Alan', 1, FALSE, FALSE, 'ACTIVE', 'Paravanlı bireysel sessiz çalışma alanı'),
(8,  'SM-03', 'Sessiz Çalışma Masası 3', 'QUIET_DESK', '2. Kat - Sessiz Alan', 1, FALSE, FALSE, 'ACTIVE', 'Akustik panelli sessiz masa'),
(9,  'SM-04', 'Sessiz Çalışma Masası 4', 'QUIET_DESK', '2. Kat - Sessiz Alan', 1, TRUE,  FALSE, 'ACTIVE', 'Sessiz okuma köşesi'),
(10, 'GO-01', 'Grup Çalışma Odası A',    'GROUP_ROOM', '3. Kat - İşbirliği',  6, TRUE,  TRUE,  'ACTIVE', '6 kişilik, akıllı tahta ve HDMI ekranlı grup odası'),
(11, 'GO-02', 'Grup Çalışma Odası B',    'GROUP_ROOM', '3. Kat - İşbirliği',  8, TRUE,  TRUE,  'ACTIVE', '8 kişilik proje ve sunum hazırlama odası'),
(12, 'GO-03', 'Grup Çalışma Odası C',    'GROUP_ROOM', '3. Kat - İşbirliği',  4, TRUE,  TRUE,  'ACTIVE', '4 kişilik ses yalıtımlı toplantı odası');

INSERT INTO workspace_bookings (id, workspace_id, user_id, booking_date, start_time, end_time, status, checked_in_at, notes) VALUES
(1, 1,  2, CURDATE(), '08:00:00', '23:00:00', 'CHECKED_IN', NOW(), 'Tüm gün tez çalışması'),
(2, 6,  3, CURDATE(), '08:00:00', '23:00:00', 'CHECKED_IN', NOW(), 'Sınav hazırlığı'),
(3, 10, 4, CURDATE(), '08:00:00', '23:00:00', 'CHECKED_IN', NOW(), 'Bitirme projesi grup toplantısı'),

(4, 2,  2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00:00', '12:00:00', 'BOOKED', NULL, 'Sabah çalışma oturumu'),
(5, 10, 3, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '14:00:00', '16:30:00', 'BOOKED', NULL, 'Ekip sunum provası'),

(6, 3,  5, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:00:00', '11:00:00', 'BOOKED', NULL, 'Check-in yapılmayan randevu örneği'),

(7, 7,  5, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '13:00:00', '15:00:00', 'NO_SHOW', NULL, '15 dakika içinde check-in yapılmadı');
