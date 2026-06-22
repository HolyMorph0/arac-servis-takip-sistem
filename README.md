# Araç Servis Takip Sistemi

JDK 25, JavaFX 25, Maven ve MySQL kullanılarak geliştirilen masaüstü araç servis yönetim uygulaması.

Bu paket **v0.5 temiz tam proje paketidir**. Önceki patchlerde oluşan iç içe klasör, `.idea`, `target`, `srcs` gibi karışıklıklar temizlendi. IntelliJ IDEA'da doğrudan bu klasör açılarak geliştirmeye devam edilebilir.

## Güncel Durum - v0.5

- Temiz tek köklü Maven proje yapısı
- Firma/tenant bazlı giriş sistemi
- Dashboard
- Müşteri yönetimi
- Araç yönetimi
- Bakım kayıtları
- Sürücü yönetimi
- Araç zimmet/atama takibi
- Servis iş emirleri
- İş emrine parça/işçilik kalemi ekleme
- Stoktan parça düşme ve silince iade etme altyapısı
- İş emri toplamını otomatik hesaplama
- PDF servis formu oluşturma
- Açık/koyu tema desteği
- MySQL schema ve demo seed dosyaları

## Kullanılan Teknolojiler

- JDK 25
- JavaFX 25
- Maven
- MySQL
- JDBC
- FXML
- CSS
- BCrypt
- Apache PDFBox

## Proje Yapısı

```text
arac-servis-takip-sistemi/
├─ src/
├─ database/
│  ├─ reset_all.sql
│  ├─ schema.sql
│  ├─ seed.sql
│  ├─ create_user_optional.sql
│  └─ patch04_service_order_items_recalc.sql
├─ pom.xml
├─ README.md
└─ .gitignore
```

GitHub'a gönderilecek ana dosyalar bunlardır. Aşağıdaki klasörler gönderilmemelidir:

```text
.idea/
target/
srcs/
*.iml
data/exports/
data/uploads/
```

## Kurulum

### 1. MySQL kullanıcı ayarı

Uygulama varsayılan olarak şu kullanıcıyla bağlanır:

```text
user: vss
password: vss12345
```

Gerekirse MySQL Workbench'te `database/create_user_optional.sql` dosyasını root yetkisiyle çalıştır.

### 2. Veritabanını sıfırdan kurma

En kolay yöntem:

1. MySQL Workbench aç.
2. `database/reset_all.sql` dosyasını aç.
3. Dosyanın tamamını çalıştır.

Bu işlem `fleet_service_db` veritabanını silip yeniden oluşturur ve demo verileri yükler.

### 3. IntelliJ IDEA ile açma

1. IntelliJ IDEA > `File > Open`
2. Direkt `arac-servis-takip-sistemi` klasörünü seç.
3. JDK olarak 25 seç.
4. Maven bağımlılıklarının inmesini bekle.
5. Çalıştır:

```bash
mvn clean javafx:run
```

## Demo Giriş Bilgileri

```text
Tenant ID: 1
E-posta: admin@demo.com
Şifre: admin123
```

## PDF Servis Formu

İş Emirleri ekranında bir iş emri seçildikten sonra **PDF Servis Formu Oluştur** butonu ile müşteriye verilebilir PDF çıktı alınabilir.

PDF içeriği:

- İş emri numarası
- Müşteri bilgileri
- Araç bilgileri
- Servis talebi / müşteri şikayeti
- Servis notları
- Parça ve işçilik kalemleri
- Parça toplamı
- İşçilik toplamı
- KDV
- Genel toplam
- Ödenen / kalan tutar
- Müşteri ve servis yetkilisi imza alanları

PDF çıktıları varsayılan olarak `data/exports/` altında saklanabilir. Bu klasör `.gitignore` içindedir ve GitHub'a gönderilmez.

## Veritabanı Bağlantısı

Bağlantı ayarları:

```text
src/main/resources/db.properties
```

Varsayılan:

```properties
db.url=jdbc:mysql://localhost:3306/fleet_service_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
db.user=vss
db.password=vss12345
db.driver=com.mysql.cj.jdbc.Driver
```

## GitHub'a Yükleme

Yeni repo açarken GitHub'da README, gitignore veya license ekleme. Repo boş olsun.

IntelliJ içinden:

```text
Version Control / Git > GitHub > Share Project on GitHub
```

Committe şu dosyalar yer almalı:

```text
src
database
pom.xml
README.md
.gitignore
```

## Sonraki Aşamalar

Planlanan geliştirmeler:

- QR kodlu bakım kartı
- Ödeme/tahsilat ekranı
- Parça/stok yönetim ekranı
- Randevu ve hatırlatma ekranı
- Daha profesyonel dashboard
- PDF tasarımının logo/firma ayarlarıyla zenginleştirilmesi
- Raporlama ekranları
- Müşteri araç geçmişi ekranı

## Portfolio Açıklaması

JavaFX ve MySQL kullanılarak geliştirilen masaüstü araç servis yönetim sistemi. Uygulama; müşteri, araç, bakım, sürücü ve zimmet yönetiminin yanında servis iş emri akışı, parça/işçilik kalemleri, otomatik toplam hesaplama, stok hareketleri ve PDF servis formu oluşturma özelliklerini içerir.
