-- Araç Servis Takip Sistemi
-- PATCH-01 demo verileri
-- Demo giriş:
-- Tenant ID: 1
-- E-posta: admin@demo.com
-- Şifre: admin123

USE fleet_service_db;

INSERT INTO tenants (tenant_id, name, tax_no, phone, email, address) VALUES
(1, 'Demo Oto Servis', '1234567890', '0312 000 00 00', 'info@demootoservis.com', 'Ankara / Türkiye');

INSERT INTO company_settings
(tenant_id, company_name, authorized_person, phone, email, tax_office, tax_no, address, invoice_prefix, currency_symbol)
VALUES
(1, 'Demo Oto Servis', 'Osman Korkmaz', '0312 000 00 00', 'info@demootoservis.com', 'Çankaya', '1234567890', 'Ankara / Türkiye', 'SRV', '₺');

INSERT INTO users (user_id, tenant_id, full_name, role, status, email, password_hash) VALUES
(1, 1, 'Demo Yönetici', 'SERVICE_ADMIN', 'ACTIVE', 'admin@demo.com', 'admin123'),
(2, 1, 'Servis Danışmanı', 'SERVICE_STAFF', 'ACTIVE', 'danisman@demo.com', 'admin123'),
(3, 1, 'Usta Kullanıcı', 'TECHNICIAN', 'ACTIVE', 'usta@demo.com', 'admin123');

INSERT INTO customers (customer_id, tenant_id, first_name, last_name, phone, email, national_id, tax_no, address, notes) VALUES
(1, 1, 'Ali', 'Yılmaz', '0555 111 22 33', 'ali.yilmaz@example.com', NULL, NULL, 'Çankaya / Ankara', 'Periyodik bakım müşterisi.'),
(2, 1, 'Ayşe', 'Demir', '0555 222 33 44', 'ayse.demir@example.com', NULL, NULL, 'Keçiören / Ankara', 'Aracı serviste, triger kontrolü bekliyor.'),
(3, 1, 'Mehmet', 'Kaya', '0555 333 44 55', 'mehmet.kaya@example.com', NULL, NULL, 'Yenimahalle / Ankara', 'Şirket aracı kullanımda.'),
(4, 1, 'Zeynep', 'Acar', '0555 444 55 66', 'zeynep.acar@example.com', NULL, NULL, 'Etimesgut / Ankara', 'Randevu müşterisi.'),
(5, 1, 'Murat', 'Koç', '0555 555 66 77', 'murat.koc@example.com', NULL, NULL, 'Mamak / Ankara', 'Ödeme bakiyesi bulunan müşteri.');

INSERT INTO vehicle
(vehicle_id, tenant_id, customer_id, public_id, plate_no, vin_no, engine_no, make, model, model_year, colour, fuel_type, transmission, current_km, status, next_maintenance_km, next_maintenance_date, notes, service_entry_date)
VALUES
(1, 1, 1, 'VSS-DEMO-0001', '06 ABC 123', 'VINDEMO0001', 'ENG0001', 'Toyota', 'Corolla', 2020, 'Beyaz', 'GASOLINE', 'AUTOMATIC', 82500, 'ACTIVE', 90000, DATE_ADD(CURRENT_DATE, INTERVAL 120 DAY), 'Periyodik bakım müşterisi.', NULL),
(2, 1, 2, 'VSS-DEMO-0002', '34 XYZ 987', 'VINDEMO0002', 'ENG0002', 'Renault', 'Megane', 2019, 'Gri', 'DIESEL', 'MANUAL', 116200, 'IN_SERVICE', 120000, DATE_ADD(CURRENT_DATE, INTERVAL 30 DAY), 'Triger ve yağ bakımı bekliyor.', CURRENT_DATE),
(3, 1, 3, 'VSS-DEMO-0003', '35 KLM 456', 'VINDEMO0003', 'ENG0003', 'Ford', 'Focus', 2021, 'Mavi', 'DIESEL', 'AUTOMATIC', 64200, 'ASSIGNED', 70000, DATE_ADD(CURRENT_DATE, INTERVAL 80 DAY), 'Şirket aracı olarak zimmetli.', NULL),
(4, 1, 4, 'VSS-DEMO-0004', '06 DEF 789', 'VINDEMO0004', 'ENG0004', 'Volkswagen', 'Passat', 2018, 'Siyah', 'DIESEL', 'AUTOMATIC', 148500, 'IN_SERVICE', 150000, DATE_ADD(CURRENT_DATE, INTERVAL 15 DAY), 'Fren sistemi kontrol edilecek.', CURRENT_DATE),
(5, 1, 5, 'VSS-DEMO-0005', '06 GHI 321', 'VINDEMO0005', 'ENG0005', 'Hyundai', 'i20', 2022, 'Kırmızı', 'GASOLINE', 'MANUAL', 35800, 'ACTIVE', 45000, DATE_ADD(CURRENT_DATE, INTERVAL 180 DAY), 'Garanti kapsamı kontrol edilecek.', NULL);

INSERT INTO drivers (driver_id, tenant_id, first_name, last_name, phone, email, license_no, license_class, status, notes) VALUES
(1, 1, 'Emre', 'Şahin', '0555 666 77 88', 'emre.sahin@example.com', 'B-123456', 'B', 'ACTIVE', 'Uzun yol tecrübesi var.'),
(2, 1, 'Selin', 'Aydın', '0555 777 88 99', 'selin.aydin@example.com', 'B-654321', 'B', 'ACTIVE', 'Servis teslimatlarında görev alıyor.'),
(3, 1, 'Can', 'Öztürk', '0555 888 99 00', 'can.ozturk@example.com', 'E-778899', 'E', 'INACTIVE', 'Geçici olarak pasif.');

INSERT INTO assignments (assignment_id, tenant_id, vehicle_id, driver_id, start_date, end_date, status, notes) VALUES
(1, 1, 3, 1, DATE_SUB(CURRENT_DATE, INTERVAL 7 DAY), NULL, 'ACTIVE', 'Demo aktif zimmet kaydı.'),
(2, 1, 5, 2, DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY), DATE_SUB(CURRENT_DATE, INTERVAL 10 DAY), 'COMPLETED', 'Teslim edildi.');

INSERT INTO parts
(part_id, tenant_id, part_code, part_name, category, brand, unit, purchase_price, sale_price, stock_quantity, min_stock_quantity, status, notes)
VALUES
(1, 1, 'YAG-5W30', '5W-30 Motor Yağı', 'Yağ', 'Castrol', 'Litre', 220.00, 320.00, 38, 10, 'ACTIVE', NULL),
(2, 1, 'FLT-YAG-001', 'Yağ Filtresi', 'Filtre', 'Bosch', 'Adet', 180.00, 300.00, 18, 5, 'ACTIVE', NULL),
(3, 1, 'FLT-HAVA-001', 'Hava Filtresi', 'Filtre', 'Mann', 'Adet', 160.00, 280.00, 7, 5, 'ACTIVE', NULL),
(4, 1, 'BAL-ON-001', 'Ön Fren Balatası', 'Fren', 'TRW', 'Takım', 850.00, 1350.00, 4, 3, 'ACTIVE', 'Minimum stoğa yakın.'),
(5, 1, 'TRG-SET-001', 'Triger Seti', 'Motor', 'Gates', 'Set', 2100.00, 3200.00, 2, 2, 'ACTIVE', 'Kritik stokta.'),
(6, 1, 'AKU-60AH', '60Ah Akü', 'Elektrik', 'Mutlu', 'Adet', 1850.00, 2600.00, 6, 2, 'ACTIVE', NULL);

INSERT INTO appointments
(appointment_id, tenant_id, customer_id, vehicle_id, appointment_at, subject, status, reminder_sent, notes)
VALUES
(1, 1, 4, 4, DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 1 DAY), 'Fren kontrolü ve genel bakım', 'PLANNED', FALSE, 'Müşteri sabah saatlerini tercih ediyor.'),
(2, 1, 1, 1, DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 3 DAY), 'Periyodik bakım', 'PLANNED', FALSE, 'Yağ ve filtre kontrolü yapılacak.'),
(3, 1, 2, 2, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 1 DAY), 'Triger kontrolü', 'ARRIVED', TRUE, 'Araç servise alındı.');

INSERT INTO service_orders
(service_order_id, tenant_id, order_no, customer_id, vehicle_id, assigned_user_id, opened_at, promised_at, closed_at, delivered_at, odometer_km, fuel_level, priority, status, customer_complaint, service_notes, subtotal_parts, subtotal_labor, discount_amount, tax_amount, grand_total, paid_amount, payment_status, qr_token)
VALUES
(1, 1, 'SRV-2026-0001', 1, 1, 2, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 15 DAY), DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 14 DAY), DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 14 DAY), DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 14 DAY), 82000, 'HALF', 'NORMAL', 'DELIVERED', 'Periyodik bakım zamanı geldi.', 'Motor yağı, yağ filtresi ve hava filtresi değiştirildi.', 1880.00, 900.00, 0.00, 500.40, 3280.40, 3280.40, 'PAID', 'QR-SRV-2026-0001'),
(2, 1, 'SRV-2026-0002', 2, 2, 3, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 2 DAY), DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 1 DAY), NULL, NULL, 116200, 'THREE_QUARTER', 'HIGH', 'WAITING_PART', 'Araçtan ses geliyor, triger kontrolü istendi.', 'Triger seti değişimi önerildi, müşteri onayı bekleniyor.', 3200.00, 1500.00, 0.00, 846.00, 5546.00, 1000.00, 'PARTIAL', 'QR-SRV-2026-0002'),
(3, 1, 'SRV-2026-0003', 4, 4, 3, CURRENT_TIMESTAMP, DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 2 DAY), NULL, NULL, 148500, 'QUARTER', 'URGENT', 'REPAIR', 'Fren pedalında titreme var.', 'Ön fren balatası ve disk kontrolü yapılıyor.', 1350.00, 1200.00, 0.00, 459.00, 3009.00, 0.00, 'UNPAID', 'QR-SRV-2026-0003'),
(4, 1, 'SRV-2026-0004', 5, 5, 2, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 5 DAY), DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 4 DAY), DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 4 DAY), NULL, 35600, 'FULL', 'NORMAL', 'COMPLETED', 'Akü zayıf uyarısı alınıyor.', 'Akü test edildi, değişim önerildi.', 2600.00, 500.00, 100.00, 540.00, 3540.00, 0.00, 'UNPAID', 'QR-SRV-2026-0004');

INSERT INTO service_order_items
(item_id, tenant_id, service_order_id, line_type, part_id, description, quantity, unit_price, line_total)
VALUES
(1, 1, 1, 'PART', 1, '5W-30 Motor Yağı', 4.00, 320.00, 1280.00),
(2, 1, 1, 'PART', 2, 'Yağ Filtresi', 1.00, 300.00, 300.00),
(3, 1, 1, 'PART', 3, 'Hava Filtresi', 1.00, 300.00, 300.00),
(4, 1, 1, 'LABOR', NULL, 'Periyodik bakım işçiliği', 1.00, 900.00, 900.00),
(5, 1, 2, 'PART', 5, 'Triger Seti', 1.00, 3200.00, 3200.00),
(6, 1, 2, 'LABOR', NULL, 'Triger değişim işçiliği', 1.00, 1500.00, 1500.00),
(7, 1, 3, 'PART', 4, 'Ön Fren Balatası', 1.00, 1350.00, 1350.00),
(8, 1, 3, 'LABOR', NULL, 'Fren sistemi kontrol ve montaj', 1.00, 1200.00, 1200.00),
(9, 1, 4, 'PART', 6, '60Ah Akü', 1.00, 2600.00, 2600.00),
(10, 1, 4, 'LABOR', NULL, 'Akü test ve montaj', 1.00, 500.00, 500.00);

INSERT INTO stock_movements
(stock_movement_id, tenant_id, part_id, service_order_id, movement_type, quantity, unit_price, movement_date, description)
VALUES
(1, 1, 1, 1, 'OUT', 4.00, 320.00, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 15 DAY), 'SRV-2026-0001 için kullanıldı.'),
(2, 1, 2, 1, 'OUT', 1.00, 300.00, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 15 DAY), 'SRV-2026-0001 için kullanıldı.'),
(3, 1, 3, 1, 'OUT', 1.00, 300.00, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 15 DAY), 'SRV-2026-0001 için kullanıldı.'),
(4, 1, 5, 2, 'OUT', 1.00, 3200.00, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 2 DAY), 'SRV-2026-0002 için rezerve edildi.'),
(5, 1, 4, 3, 'OUT', 1.00, 1350.00, CURRENT_TIMESTAMP, 'SRV-2026-0003 için kullanıldı.'),
(6, 1, 6, 4, 'OUT', 1.00, 2600.00, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 5 DAY), 'SRV-2026-0004 için kullanıldı.');

INSERT INTO payments
(payment_id, tenant_id, service_order_id, customer_id, payment_date, amount, method, note)
VALUES
(1, 1, 1, 1, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 14 DAY), 3280.40, 'CARD', 'Tam ödeme alındı.'),
(2, 1, 2, 2, DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 1 DAY), 1000.00, 'CASH', 'Kapora alındı.');

INSERT INTO maintenance
(maint_id, tenant_id, vehicle_id, service_order_id, maint_date, maint_type, odometer_km, description, cost)
VALUES
(1, 1, 1, 1, DATE_SUB(CURRENT_DATE, INTERVAL 15 DAY), 'Yağ ve filtre değişimi', 82000, 'Motor yağı, yağ filtresi ve hava filtresi değiştirildi.', 3280.40),
(2, 1, 2, 2, DATE_SUB(CURRENT_DATE, INTERVAL 2 DAY), 'Triger kontrolü', 116200, 'Triger seti kontrol edildi, değişim önerildi.', 5546.00),
(3, 1, 4, 3, CURRENT_DATE, 'Fren sistemi bakımı', 148500, 'Ön fren balatası ve fren sistemi kontrol ediliyor.', 3009.00),
(4, 1, 5, 4, DATE_SUB(CURRENT_DATE, INTERVAL 5 DAY), 'Akü kontrolü', 35600, 'Akü test edildi, değişim önerildi.', 3540.00);

INSERT INTO service_order_attachments
(attachment_id, tenant_id, service_order_id, file_type, file_name, file_path, note)
VALUES
(1, 1, 1, 'PDF', 'SRV-2026-0001-servis-formu.pdf', 'data/exports/SRV-2026-0001-servis-formu.pdf', 'Demo PDF çıktı kaydı.'),
(2, 1, 3, 'PHOTO', '06DEF789-fren-oncesi.jpg', 'data/uploads/06DEF789-fren-oncesi.jpg', 'Demo hasar/fren fotoğrafı.');

INSERT INTO reminders
(reminder_id, tenant_id, customer_id, vehicle_id, service_order_id, reminder_type, due_at, status, message)
VALUES
(1, 1, 1, 1, NULL, 'NEXT_MAINTENANCE', DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 120 DAY), 'OPEN', '06 ABC 123 plakalı araç için sonraki bakım zamanı yaklaşıyor.'),
(2, 1, 2, 2, 2, 'PAYMENT', DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 3 DAY), 'OPEN', 'SRV-2026-0002 için kalan ödeme hatırlatması.'),
(3, 1, 4, 4, 3, 'APPOINTMENT', DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 1 DAY), 'OPEN', 'Fren kontrolü randevusu hatırlatması.');

INSERT INTO audit_logs
(audit_id, tenant_id, user_id, entity_type, entity_id, action, message)
VALUES
(1, 1, 1, 'SYSTEM', NULL, 'SEED', 'PATCH-01 demo verileri yüklendi.'),
(2, 1, 2, 'SERVICE_ORDER', 1, 'CREATE', 'SRV-2026-0001 demo iş emri oluşturuldu.'),
(3, 1, 3, 'SERVICE_ORDER', 3, 'UPDATE', 'Fren sistemi bakım süreci başlatıldı.');
