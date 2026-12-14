-- Migration tambahan untuk CRUD laporan kerusakan, kotak saran, dan kontak karyawan.
-- Jalankan di Supabase SQL Editor pada project yang sama (schema aplikasi: mobile).
-- Migration idempotent: aman dijalankan ulang setelah memeriksa hasil sebelumnya.

BEGIN;

-- 1) Pastikan nomor handphone karyawan mempunyai kolom kanonis yang dipakai Android.
ALTER TABLE mobile.karyawan
    ADD COLUMN IF NOT EXISTS no_telepon TEXT;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'mobile'
          AND table_name = 'karyawan'
          AND column_name = 'telepon'
    ) THEN
        EXECUTE $sql$
            UPDATE mobile.karyawan
            SET no_telepon = COALESCE(NULLIF(no_telepon, ''), telepon::TEXT)
            WHERE no_telepon IS NULL OR no_telepon = ''
        $sql$;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'mobile'
          AND table_name = 'karyawan'
          AND column_name = 'nomor_hp'
    ) THEN
        EXECUTE $sql$
            UPDATE mobile.karyawan
            SET no_telepon = COALESCE(NULLIF(no_telepon, ''), nomor_hp::TEXT)
            WHERE no_telepon IS NULL OR no_telepon = ''
        $sql$;
    END IF;
END
$$;

-- 2) Kolom laporan_kerusakan mengikuti kolom yang terlihat pada Table Editor.
ALTER TABLE mobile.laporan_kerusakan
    ADD COLUMN IF NOT EXISTS nama_peralatan VARCHAR,
    ADD COLUMN IF NOT EXISTS lokasi VARCHAR,
    ADD COLUMN IF NOT EXISTS deskripsi TEXT,
    ADD COLUMN IF NOT EXISTS gambar_url TEXT,
    ADD COLUMN IF NOT EXISTS tanggal_laporan DATE DEFAULT CURRENT_DATE,
    ADD COLUMN IF NOT EXISTS tingkat_kerusakan VARCHAR,
    ADD COLUMN IF NOT EXISTS status VARCHAR DEFAULT 'Baru';

ALTER TABLE mobile.laporan_kerusakan
    ALTER COLUMN tanggal_laporan SET DEFAULT CURRENT_DATE,
    ALTER COLUMN status SET DEFAULT 'Baru';

-- 3) Kolom kanonis kotak_saran. Nama 'sekolah' dan 'saran' digunakan oleh Android.
ALTER TABLE mobile.kotak_saran
    ADD COLUMN IF NOT EXISTS sekolah TEXT,
    ADD COLUMN IF NOT EXISTS saran TEXT,
    ADD COLUMN IF NOT EXISTS user_id UUID,
    ADD COLUMN IF NOT EXISTS nama_pengirim TEXT,
    ADD COLUMN IF NOT EXISTS role_pengirim TEXT,
    ADD COLUMN IF NOT EXISTS status TEXT DEFAULT 'Dikirim',
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ DEFAULT NOW();

-- Backfill dari kolom lama hanya bila kolom tersebut memang ada.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'mobile' AND table_name = 'kotak_saran' AND column_name = 'nama_sekolah'
    ) THEN
        EXECUTE $sql$
            UPDATE mobile.kotak_saran
            SET sekolah = COALESCE(NULLIF(sekolah, ''), nama_sekolah::TEXT)
            WHERE sekolah IS NULL OR sekolah = ''
        $sql$;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'mobile' AND table_name = 'kotak_saran' AND column_name = 'isi_saran'
    ) THEN
        EXECUTE $sql$
            UPDATE mobile.kotak_saran
            SET saran = COALESCE(NULLIF(saran, ''), isi_saran::TEXT)
            WHERE saran IS NULL OR saran = ''
        $sql$;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'mobile' AND table_name = 'kotak_saran' AND column_name = 'pesan'
    ) THEN
        EXECUTE $sql$
            UPDATE mobile.kotak_saran
            SET saran = COALESCE(NULLIF(saran, ''), pesan::TEXT)
            WHERE saran IS NULL OR saran = ''
        $sql$;
    END IF;
END
$$;

ALTER TABLE mobile.kotak_saran
    ALTER COLUMN status SET DEFAULT 'Dikirim',
    ALTER COLUMN created_at SET DEFAULT NOW(),
    ALTER COLUMN updated_at SET DEFAULT NOW();

-- 4) Trigger updated_at untuk kotak_saran.
CREATE OR REPLACE FUNCTION mobile.set_operational_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS set_kotak_saran_updated_at ON mobile.kotak_saran;
CREATE TRIGGER set_kotak_saran_updated_at
    BEFORE UPDATE ON mobile.kotak_saran
    FOR EACH ROW EXECUTE FUNCTION mobile.set_operational_updated_at();

-- 5) RLS + grants laporan kerusakan: semua user terautentikasi boleh membaca,
-- hanya Penanggung Jawab Dapur yang boleh membuat, mengubah, dan menghapus.
ALTER TABLE mobile.laporan_kerusakan ENABLE ROW LEVEL SECURITY;
GRANT USAGE ON SCHEMA mobile TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON mobile.laporan_kerusakan TO authenticated;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA mobile TO authenticated;

DROP POLICY IF EXISTS "Authenticated read laporan kerusakan" ON mobile.laporan_kerusakan;
DROP POLICY IF EXISTS "Dapur insert laporan kerusakan" ON mobile.laporan_kerusakan;
DROP POLICY IF EXISTS "Dapur update laporan kerusakan" ON mobile.laporan_kerusakan;
DROP POLICY IF EXISTS "Dapur delete laporan kerusakan" ON mobile.laporan_kerusakan;

CREATE POLICY "Authenticated read laporan kerusakan"
ON mobile.laporan_kerusakan FOR SELECT TO authenticated
USING (TRUE);

CREATE POLICY "Dapur insert laporan kerusakan"
ON mobile.laporan_kerusakan FOR INSERT TO authenticated
WITH CHECK (
    EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

CREATE POLICY "Dapur update laporan kerusakan"
ON mobile.laporan_kerusakan FOR UPDATE TO authenticated
USING (
    EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
)
WITH CHECK (
    EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

CREATE POLICY "Dapur delete laporan kerusakan"
ON mobile.laporan_kerusakan FOR DELETE TO authenticated
USING (
    EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

-- 6) RLS kotak_saran:
-- Sekolah dapat membuat/melihat/mengubah/menghapus sarannya sendiri selama status masih Dikirim.
-- Penanggung Jawab Dapur dapat membaca semua saran dan memperbarui/ menghapus untuk tindak lanjut.
ALTER TABLE mobile.kotak_saran ENABLE ROW LEVEL SECURITY;
GRANT SELECT, INSERT, UPDATE, DELETE ON mobile.kotak_saran TO authenticated;

DROP POLICY IF EXISTS "Read own or dapur kotak saran" ON mobile.kotak_saran;
DROP POLICY IF EXISTS "School insert own kotak saran" ON mobile.kotak_saran;
DROP POLICY IF EXISTS "School or dapur insert kotak saran" ON mobile.kotak_saran;
DROP POLICY IF EXISTS "School edit own pending or dapur kotak saran" ON mobile.kotak_saran;
DROP POLICY IF EXISTS "School delete own pending or dapur kotak saran" ON mobile.kotak_saran;

CREATE POLICY "Read own or dapur kotak saran"
ON mobile.kotak_saran FOR SELECT TO authenticated
USING (
    user_id = (SELECT auth.uid())
    OR EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

CREATE POLICY "School or dapur insert kotak saran"
ON mobile.kotak_saran FOR INSERT TO authenticated
WITH CHECK (
    user_id = (SELECT auth.uid())
    AND EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role IN ('Penanggung Jawab Sekolah', 'Penanggung Jawab Dapur')
    )
);

CREATE POLICY "School edit own pending or dapur kotak saran"
ON mobile.kotak_saran FOR UPDATE TO authenticated
USING (
    (user_id = (SELECT auth.uid()) AND status = 'Dikirim')
    OR EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
)
WITH CHECK (
    (user_id = (SELECT auth.uid()) AND status IN ('Dikirim', 'Diterima', 'Diproses', 'Selesai'))
    OR EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

CREATE POLICY "School delete own pending or dapur kotak saran"
ON mobile.kotak_saran FOR DELETE TO authenticated
USING (
    (user_id = (SELECT auth.uid()) AND status = 'Dikirim')
    OR EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

-- 7) Sekolah target dapat dibaca oleh user terautentikasi.
ALTER TABLE mobile.sekolah ENABLE ROW LEVEL SECURITY;
GRANT SELECT ON mobile.sekolah TO authenticated;
DROP POLICY IF EXISTS "Authenticated read sekolah" ON mobile.sekolah;
CREATE POLICY "Authenticated read sekolah"
ON mobile.sekolah FOR SELECT TO authenticated
USING (TRUE);

-- 8) Bucket bukti foto laporan.
INSERT INTO storage.buckets (id, name, public)
VALUES ('laporan-kerusakan', 'laporan-kerusakan', TRUE)
ON CONFLICT (id) DO UPDATE SET public = EXCLUDED.public;

DROP POLICY IF EXISTS "Public read laporan kerusakan images" ON storage.objects;
DROP POLICY IF EXISTS "Dapur upload laporan kerusakan images" ON storage.objects;
DROP POLICY IF EXISTS "Dapur update laporan kerusakan images" ON storage.objects;
DROP POLICY IF EXISTS "Dapur delete laporan kerusakan images" ON storage.objects;

CREATE POLICY "Public read laporan kerusakan images"
ON storage.objects FOR SELECT TO anon, authenticated
USING (bucket_id = 'laporan-kerusakan');

CREATE POLICY "Dapur upload laporan kerusakan images"
ON storage.objects FOR INSERT TO authenticated
WITH CHECK (
    bucket_id = 'laporan-kerusakan'
    AND EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

CREATE POLICY "Dapur update laporan kerusakan images"
ON storage.objects FOR UPDATE TO authenticated
USING (
    bucket_id = 'laporan-kerusakan'
    AND EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
)
WITH CHECK (
    bucket_id = 'laporan-kerusakan'
    AND EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

CREATE POLICY "Dapur delete laporan kerusakan images"
ON storage.objects FOR DELETE TO authenticated
USING (
    bucket_id = 'laporan-kerusakan'
    AND EXISTS (
        SELECT 1 FROM mobile.users u
        WHERE u.id = (SELECT auth.uid())
          AND u.role = 'Penanggung Jawab Dapur'
    )
);

COMMIT;

-- Refresh PostgREST schema cache so the new columns are recognized immediately.
NOTIFY pgrst, 'reload schema';
