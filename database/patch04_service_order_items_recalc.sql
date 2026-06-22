-- PATCH-04: İş emri parça/işçilik toplamlarını yeniden hesaplama
-- Normalde PATCH-01 sonrası bu tablo ve demo veriler zaten vardır.
-- Bu dosyayı yalnızca İş Emirleri ekranında toplamlar hatalı görünürse çalıştır.

USE fleet_service_db;

UPDATE service_orders so
LEFT JOIN (
    SELECT tenant_id, service_order_id,
           COALESCE(SUM(CASE WHEN line_type = 'PART' THEN line_total ELSE 0 END), 0) AS subtotal_parts,
           COALESCE(SUM(CASE WHEN line_type IN ('LABOR', 'SERVICE', 'OTHER') THEN line_total ELSE 0 END), 0) AS subtotal_labor
    FROM service_order_items
    GROUP BY tenant_id, service_order_id
) x ON x.tenant_id = so.tenant_id AND x.service_order_id = so.service_order_id
SET so.subtotal_parts = COALESCE(x.subtotal_parts, 0),
    so.subtotal_labor = COALESCE(x.subtotal_labor, 0),
    so.tax_amount = ROUND(GREATEST(COALESCE(x.subtotal_parts, 0) + COALESCE(x.subtotal_labor, 0) - so.discount_amount, 0) * 0.18, 2),
    so.grand_total = ROUND(GREATEST(COALESCE(x.subtotal_parts, 0) + COALESCE(x.subtotal_labor, 0) - so.discount_amount, 0) * 1.18, 2),
    so.payment_status = CASE
        WHEN so.paid_amount <= 0 THEN 'UNPAID'
        WHEN so.paid_amount >= ROUND(GREATEST(COALESCE(x.subtotal_parts, 0) + COALESCE(x.subtotal_labor, 0) - so.discount_amount, 0) * 1.18, 2) THEN 'PAID'
        ELSE 'PARTIAL'
    END;
