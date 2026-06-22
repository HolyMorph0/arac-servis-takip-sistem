-- Opsiyonel MySQL kullanıcı oluşturma scripti.
-- Bunu root yetkili kullanıcıyla çalıştırman gerekir.
-- Eğer uygulama zaten veritabanına bağlanıyorsa bunu çalıştırmana gerek yok.

CREATE USER IF NOT EXISTS 'vss'@'localhost' IDENTIFIED BY 'vss12345';
GRANT ALL PRIVILEGES ON fleet_service_db.* TO 'vss'@'localhost';
FLUSH PRIVILEGES;
