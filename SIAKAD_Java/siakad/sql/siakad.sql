DROP DATABASE IF EXISTS db_siakad;
CREATE DATABASE db_siakad;
USE db_siakad;

CREATE TABLE tb_user (
  id_user     VARCHAR(20) PRIMARY KEY,
  nama_user   VARCHAR(50) NOT NULL,
  password    VARCHAR(64) NOT NULL,
  hak_akses   ENUM('ADMIN','DOSEN','MAHASISWA') NOT NULL,
  status_akun ENUM('PENDING','AKTIF','DITOLAK') NOT NULL DEFAULT 'PENDING'
);

CREATE TABLE tb_dosen (
  nidn   VARCHAR(15) PRIMARY KEY,
  nama   VARCHAR(50) NOT NULL,
  email  VARCHAR(50)
);

CREATE TABLE tb_mahasiswa (
  nim        VARCHAR(15) PRIMARY KEY,
  nama       VARCHAR(50) NOT NULL,
  prodi      VARCHAR(40) NOT NULL,
  angkatan   INT NOT NULL,
  alamat     VARCHAR(100),
  no_hp      VARCHAR(15),
  berkas     VARCHAR(100),
  nidn_wali  VARCHAR(15),
  FOREIGN KEY (nidn_wali) REFERENCES tb_dosen(nidn)
);

CREATE TABLE tb_matakuliah (
  kode_mk  VARCHAR(10) PRIMARY KEY,
  nama_mk  VARCHAR(50) NOT NULL,
  sks      INT NOT NULL,
  semester INT NOT NULL,
  nidn     VARCHAR(15),
  FOREIGN KEY (nidn) REFERENCES tb_dosen(nidn)
);

CREATE TABLE tb_pembayaran (
  id_bayar   INT AUTO_INCREMENT PRIMARY KEY,
  nim        VARCHAR(15) NOT NULL,
  periode    VARCHAR(12) NOT NULL,
  jenis      VARCHAR(10) NOT NULL,
  jumlah     INT NOT NULL,
  tgl_bayar  DATE NOT NULL,
  FOREIGN KEY (nim) REFERENCES tb_mahasiswa(nim)
);

CREATE TABLE tb_krs (
  id_krs   INT AUTO_INCREMENT PRIMARY KEY,
  nim      VARCHAR(15) NOT NULL,
  periode  VARCHAR(12) NOT NULL,
  tgl_isi  DATE NOT NULL,
  status   ENUM('DIAJUKAN','DISETUJUI','DITOLAK') NOT NULL DEFAULT 'DIAJUKAN',
  FOREIGN KEY (nim) REFERENCES tb_mahasiswa(nim)
);

CREATE TABLE tb_krs_detail (
  id_krs  INT NOT NULL,
  kode_mk VARCHAR(10) NOT NULL,
  PRIMARY KEY (id_krs, kode_mk),
  FOREIGN KEY (id_krs) REFERENCES tb_krs(id_krs) ON DELETE CASCADE,
  FOREIGN KEY (kode_mk) REFERENCES tb_matakuliah(kode_mk)
);

CREATE TABLE tb_absensi (
  id_absen  INT AUTO_INCREMENT PRIMARY KEY,
  nim       VARCHAR(15) NOT NULL,
  kode_mk   VARCHAR(10) NOT NULL,
  pertemuan INT NOT NULL,
  tanggal   DATE NOT NULL,
  status    ENUM('HADIR','IZIN','SAKIT','ALPA') NOT NULL,
  FOREIGN KEY (nim) REFERENCES tb_mahasiswa(nim),
  FOREIGN KEY (kode_mk) REFERENCES tb_matakuliah(kode_mk)
);

CREATE TABLE tb_nilai (
  id_nilai    INT AUTO_INCREMENT PRIMARY KEY,
  nim         VARCHAR(15) NOT NULL,
  kode_mk     VARCHAR(10) NOT NULL,
  periode     VARCHAR(12) NOT NULL,
  tugas       DOUBLE NOT NULL,
  uts         DOUBLE NOT NULL,
  uas         DOUBLE NOT NULL,
  nilai_akhir DOUBLE NOT NULL,
  huruf       VARCHAR(2) NOT NULL,
  bobot       DOUBLE NOT NULL,
  UNIQUE KEY uq_nilai (nim, kode_mk, periode),
  FOREIGN KEY (nim) REFERENCES tb_mahasiswa(nim),
  FOREIGN KEY (kode_mk) REFERENCES tb_matakuliah(kode_mk)
);

INSERT INTO tb_user VALUES
('admin',   'Administrator',           SHA2('admin123',256), 'ADMIN',     'AKTIF'),
('1001',    'Dr. Budi Santoso',        SHA2('dosen123',256), 'DOSEN',     'AKTIF'),
('1002',    'Siti Aminah, M.Kom',      SHA2('dosen123',256), 'DOSEN',     'AKTIF'),
('2024001', 'Muhammad Najwan Pratomo', SHA2('mhs123',256),   'MAHASISWA', 'AKTIF'),
('2024002', 'Rafli Ramadhan',          SHA2('mhs123',256),   'MAHASISWA', 'PENDING');

INSERT INTO tb_dosen VALUES
('1001','Dr. Budi Sampurna','budi@kampus.ac.id'),
('1002','Siti Aminah, M.Kom','siti@kampus.ac.id');

INSERT INTO tb_mahasiswa VALUES
('2024001','Muhammad Najwan Pratomo','Teknik Informatika',2024,'Tangerang','082112115282','ktp_najwan.pdf','1001'),
('2024002','Rafli Ramadhan','Teknik Informatika',2024,'Tangerang Selatan','081200000001','ktp_rafli.pdf','1001');

INSERT INTO tb_matakuliah VALUES
('TI101','Pemrograman 1',3,1,'1001'),
('TI102','Basis Data 1',3,1,'1002'),
('TI103','Matematika Diskrit',3,1,'1002'),
('TI104','Interaksi Manusia dan Komputer',2,1,'1001'),
('TI105','Teori Bahasa dan Automata',3,1,'1002');

INSERT INTO tb_pembayaran (nim,periode,jenis,jumlah,tgl_bayar) VALUES
('2024001','2026/2027-1','SPP',2500000,CURDATE());
