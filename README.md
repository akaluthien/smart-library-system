# Akıllı Kütüphane ve Çalışma Alanı Yönetim Sistemi

Java 17, JavaFX 21 ve MySQL 8 kullanılarak geliştirilmiş; **"Editorial Warm Paper & Forest"** tasarım dili, Açık/Koyu tema desteği, `Ctrl+K` hızlı arama paleti, rol tabanlı erişim kontrolü, transaction garantili kitap ödünç/bekleme listesi ve kat haritalı çalışma alanı randevu yönetim sistemi.

---

## Temel Özellikler

- **Modern Arayüz & Kullanıcı Deneyimi:**
  - **Editorial Tema & Gece/Gündüz Modu:** Açık (Warm Paper & Forest) ve Koyu (Dark Anthracite & Sage) temalar arasında üst bardan veya giriş ekranından tek tıkla geçiş; temaya uyumlu takvim, diyalog ve grafikler.
  - **`Ctrl+K` Hızlı Komut & Arama Paleti:** Tüm sayfalara ve kitap kataloğuna klavyeden anlık erişim.
  - **Toast Bildirimleri & Arka Plan İşlemleri:** Ekranı kilitlemeyen sağ alt bildirim kartları, üst yükleme çizgisi ve yerleşik JDBC bağlantı havuzu.
- **Kimlik Doğrulama, Rol ve Üye Yönetimi (`MEMBER` / `ADMIN`):**
  - Giriş ve Üye Kayıt ekranları; RFC uyumlu e-posta ve alan uzunluğu doğrulamaları.
  - Şifreler `PBKDF2WithHmacSHA256` (65.536 iterasyon + 16 bayt rastgele tuz) ile özetlenerek saklanır.
  - Yönetici **Üye Yönetimi** ekranından üyeleri arayabilir, aktif/pasif yapabilir, rol değiştirebilir ve şifre sıfırlayabilir.
- **Görsel Kitap Kataloğu, Ödünç Limitleri & Bekleme Listesi:**
  - Kategori şeritli **Kart** ızgarası ve **Tablo** görünümü arasında tek tıkla geçiş; kitap detay penceresi (`Detay` / çift tık).
  - Katalog kartlarında doğrudan **"Sizde Ödünçte"**, **"Size Rezerve"**, **"Bekleme Listesinden Ayrıl"** ve **"Bekleme Listesine Katıl"** durumları.
  - MySQL Transaction (`setAutoCommit(false)` + `FOR UPDATE`) ile atomik ödünç alma; gecikmiş kitabı, ödenmemiş cezası bulunan veya aktif ödünç limitini (`library.max_active_loans`) dolduran üyelerin yeni ödünç alması engellenir.
  - Kopya iade edildiğinde veya yeni kopya eklendiğinde sıradaki ilk üye için `library.reservation.hold_hours` (varsayılan 48 saat) süreyle otomatik `RESERVED` yapılır; süre dolduğunda hak otomatik olarak sıradaki üyeye devredilir.
- **Kat Haritalı Çalışma Masası ve Grup Odası Randevu Sistemi:**
  - Tarih, saat aralığı (`08:00 - 23:00`), hızlı saat slotları (`09:00–11:00` vb.) ve alan tipine göre kat bazlı **Görsel Harita** veya **Tablo** görünümü.
  - Transaction içinde zaman çakışması engelleme, zamanında **Check-in Yap**ma ve başlangıçtan 15 dakika geçmesine rağmen check-in yapılmayan kayıtları otomatik `NO_SHOW` durumuna düşürme mekanizması.
- **Admin Paneli ve İstatistikler:**
  - Kitap & fiziksel kopya ekleme/düzenleme/silme, çalışma alanı ekleme/silme ve bakıma alma.
  - İade onaylama ve iade edilmiş ödünçler için ceza tahsilatı (`PAID`) veya ceza affetme (`WAIVED`).
  - Dairesel anlık doluluk halkası (`OccupancyRing`), `BarChart` (En Çok Okunan Kitaplar), `PieChart` (Alan Tipine Göre Randevular) ve gecikmiş kitaplar listesi.

---

## Gereksinimler

- **Java JDK:** 17 veya üzeri
- **Apache Maven:** 3.8 veya üzeri
- **MySQL Server:** 8.0 veya üzeri

---

## Kurulum ve Çalıştırma Adımları

### 1. Veritabanını Oluşturun ve Örnek Verileri Yükleyin

MySQL terminalinizde (veya MySQL Workbench üzerinden) sırasıyla `sql/schema.sql` ve `sql/seed.sql` dosyalarını çalıştırın (`seed.sql` içinde **24 kitap** ve **52 fiziksel kopya** bulunur):

```sql
SOURCE sql/schema.sql;
SOURCE sql/seed.sql;
```

Alternatif olarak komut satırından:

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/seed.sql
```

> **Not:** Mevcut veritabanını sıfırlamadan yalnızca yeni eklenen 12 kitap ve 25 kopyayı yüklemek için `sql/add_books.sql` dosyasını çalıştırabilirsiniz (`mysql -u root -p < sql/add_books.sql`).

### 2. Veritabanı Bağlantı Ayarlarını Yapılandırın

Proje kök dizinindeki `config.properties.example` dosyasını `config.properties` adıyla kopyalayıp kendi MySQL bilgilerinize göre düzenleyin (boş MySQL şifresi için `db.password=` bırakabilirsiniz):

```properties
db.url=jdbc:mysql://localhost:3306/smart_library?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Europe/Istanbul&characterEncoding=UTF-8
db.username=root
db.password=
library.loan.days=14
library.max_active_loans=5
library.penalty.daily_rate=5.00
library.noshow.grace_minutes=15
library.reservation.hold_hours=48
```

### 3. Uygulamayı ve Testleri Çalıştırın

Proje kök dizinindeki `run.bat` dosyasına çift tıklayabilir veya terminalden çalıştırabilirsiniz:

```bat
run.bat
```

Alternatif olarak doğrudan Maven komutlarıyla:

```bash
mvn test
mvn javafx:run
mvn clean compile
```

---

## Hazır Demo Hesapları (`sql/seed.sql`)

| Rol | E-posta | Şifre | Açıklama |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin@kutuphane.edu` | `Admin123!` | Tüm yönetim paneli, üye yönetimi, iade onaylama, ceza tahsilatı/affı |
| **MEMBER** | `ayse.yilmaz@kutuphane.edu` | `Uye123!` | Ödünç, bekleme listesi, çalışma masası randevuları |
| **MEMBER** | `mehmet.demir@kutuphane.edu` | `Uye123!` | Örnek aktif ödünçler ve randevular |
| **MEMBER** | `zeynep.kaya@kutuphane.edu` | `Uye123!` | Örnek gecikmiş ödünç ve ödenmemiş ceza |
| **MEMBER** | `can.ozturk@kutuphane.edu` | `Uye123!` | Örnek No-Show randevu ve gecikmiş ödünçler |

---

## İş Kurallarını Hızlıca Test Etme Rehberi

1. **Bekleme Listesi & Otomatik `RESERVED` Testi:**
   - `seed.sql` içinde **Design Patterns** (`id=2`) ve **Tutunamayanlar** (`id=9`) kitaplarının tüm kopyaları `LOANED` durumundadır ve `ayse.yilmaz@kutuphane.edu` bekleme listesinde 1. sıradadır.
   - `admin@kutuphane.edu` ile giriş yapıp **İade & Ödünç İşlemleri** ekranından *Design Patterns* kitabının iadesini onaylayın.
   - Sistem kopyayı otomatik `RESERVED` yapacak ve Ayşe'nin **Kitap Kataloğu** / **Ödünçlerim & Bekleme Listem** ekranlarında rezerve kopyayı teslim alma butonu aktif olacaktır.
2. **Zaman Çakışması (Overlap Prevention) Testi:**
   - Yarın `10:00 - 12:00` arasında `PM-02` masası için mevcut bir randevu vardır. Aynı masa ve kesişen bir saat aralığıyla (örn. `11:00 - 13:00`) randevu almaya çalışıldığında sistem Transaction içinde çakışmayı engeller.
3. **15 Dakika No-Show Kontrolü Testi:**
   - `seed.sql` içinde dünden kalma `BOOKED` durumunda bir randevu vardır. Uygulama açıldığında veya **No-Show Kontrolü Çalıştır** butonuna basıldığında bu kayıt otomatik olarak `NO_SHOW` durumuna düşer.
4. **Gecikme Cezası & Tahsilat / Affetme Testi:**
   - Süresi geçmiş ödünçler için `5.00 TL/gün` oranıyla `UNPAID` cezalar oluşturulur; kitap iade edildikten sonra Admin panelindeki **Ceza Tahsilatı** ekranından **Ödendi İşaretle** veya **Affet** ile işlem tamamlanabilir.
