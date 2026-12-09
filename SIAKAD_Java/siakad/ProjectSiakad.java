import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ProjectSiakad {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ex) {
        }
        SwingUtilities.invokeLater(new Runnable() {
            public void run() { new FormLogin(); }
        });
    }
}

class Koneksi {
    static final String HOST = "localhost";
    static final String PORT = "3306";
    static final String DB   = "db_siakad";
    static final String USER = "root";
    static final String PASS = "";

    static final String[] DRIVER = {"com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver", "org.mariadb.jdbc.Driver"};
    static final String[] PREFIX = {"jdbc:mysql", "jdbc:mysql", "jdbc:mariadb"};

    public static Connection getConnection() throws SQLException {
        for (int i = 0; i < DRIVER.length; i++) {
            try {
                Class.forName(DRIVER[i]);
                String url = PREFIX[i] + "://" + HOST + ":" + PORT + "/" + DB;
                return DriverManager.getConnection(url, USER, PASS);
            } catch (ClassNotFoundException ex) {
            }
        }
        throw new SQLException("JDBC Driver tidak ditemukan. Pastikan file mysql-connector .jar ada di folder lib");
    }
}

class Session {
    public static String id;
    public static String nama;
    public static String role;

    public static void bersihkan() {
        id = null;
        nama = null;
        role = null;
    }
}

class Util {
    public static final String PERIODE = "2026/2027-1";

    public static final String[] PRODI = {"Teknik Informatika", "Sistem Informasi", "Teknik Elektro", "Manajemen"};
    public static final String[] STATUS_ABSEN = {"HADIR", "IZIN", "SAKIT", "ALPA"};
    public static final String[] JENIS_BAYAR = {"SPP", "UKT"};
    public static final String[] HURUF = {"A", "B", "C", "D", "E"};
    public static final double[] BATAS = {80, 70, 60, 50, 0};
    public static final double[] BOBOT = {4, 3, 2, 1, 0};
    public static final double[] PERSEN = {0.3, 0.3, 0.4};
    public static final String[] BULAN = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"};

    public static String hash(String teks) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(teks.getBytes());
            byte[] b = md.digest();
            StringBuffer sb = new StringBuffer();
            for (int i = 0; i < b.length; i++) {
                sb.append(Integer.toString((b[i] & 0xff) + 0x100, 16).substring(1));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new RuntimeException("Kesalahan hash SHA-256", ex);
        }
    }

    public static String huruf(double nilai) {
        for (int i = 0; i < BATAS.length; i++) {
            if (nilai >= BATAS[i]) return HURUF[i];
        }
        return "E";
    }

    public static double bobot(String huruf) {
        for (int i = 0; i < HURUF.length; i++) {
            if (HURUF[i].equals(huruf)) return BOBOT[i];
        }
        return 0;
    }

    public static String rupiah(long n) {
        return "Rp " + String.format("%,d", n).replace(',', '.');
    }

    public static String desimal(double d) {
        return String.format(java.util.Locale.US, "%.2f", d);
    }

    private static void isiParam(PreparedStatement ps, Object[] p) throws SQLException {
        for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
    }

    public static DefaultTableModel tabel(String sql, Object... p) throws SQLException {
        try (Connection cn = Koneksi.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                isiParam(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData md = rs.getMetaData();
                    int n = md.getColumnCount();
                    String[] kolom = new String[n];
                    for (int i = 0; i < n; i++) kolom[i] = md.getColumnLabel(i + 1);
                    DefaultTableModel m = new DefaultTableModel(kolom, 0) {
                        public boolean isCellEditable(int r, int c) { return false; }
                    };
                    while (rs.next()) {
                        Object[] baris = new Object[n];
                        for (int i = 0; i < n; i++) baris[i] = rs.getObject(i + 1);
                        m.addRow(baris);
                    }
                    return m;
                }
            }
        }
    }

    public static int exec(String sql, Object... p) throws SQLException {
        try (Connection cn = Koneksi.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                isiParam(ps, p);
                return ps.executeUpdate();
            }
        }
    }

    public static String scalar(String sql, Object... p) throws SQLException {
        try (Connection cn = Koneksi.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                isiParam(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Object o = rs.getObject(1);
                        return o == null ? null : o.toString();
                    }
                    return null;
                }
            }
        }
    }

    public static String[] daftar(String sql, Object... p) throws SQLException {
        ArrayList<String> list = new ArrayList<String>();
        try (Connection cn = Koneksi.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                isiParam(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) list.add(rs.getString(1));
                }
            }
        }
        return list.toArray(new String[0]);
    }

    public static boolean sudahBayar(String nim) throws SQLException {
        String n = scalar("SELECT COUNT(*) FROM tb_pembayaran WHERE nim=? AND periode=?", nim, PERIODE);
        return n != null && Integer.parseInt(n) > 0;
    }

    public static void pesanError(Component parent, Exception ex) {
        JOptionPane.showMessageDialog(parent, "Terjadi kesalahan:\n" + ex.getMessage(),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component parent, String pesan) {
        JOptionPane.showMessageDialog(parent, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void peringatan(Component parent, String pesan) {
        JOptionPane.showMessageDialog(parent, pesan, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    public static void tampilCetak(Component parent, String judul, String isi, String namaFile) {
        JTextArea area = new JTextArea(isi, 22, 60);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setEditable(false);
        Object[] tombol = {"Simpan ke file .txt", "Tutup"};
        int pilih = JOptionPane.showOptionDialog(parent, new JScrollPane(area), judul,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, tombol, tombol[1]);
        if (pilih == 0) {
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File(namaFile));
            if (fc.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
                try (PrintWriter pw = new PrintWriter(new FileWriter(fc.getSelectedFile()))) {
                    pw.print(isi);
                    info(parent, "Berhasil disimpan ke " + fc.getSelectedFile().getAbsolutePath());
                } catch (IOException ex) {
                    pesanError(parent, ex);
                }
            }
        }
    }
}

abstract class PanelDasar extends JPanel {
    public abstract void muat();

    protected void isiTabel(JTable t, String sql, Object... p) {
        try {
            t.setModel(Util.tabel(sql, p));
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    protected void taruh(JPanel panel, JComponent c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        panel.add(c);
    }
}

class PanelMaster extends PanelDasar {
    private String namaTabel;
    private String[] kolom;
    private String[] label;
    private Object[] pilihan;
    private JComponent[] input;
    private JTable tabel = new JTable();
    private JButton btnTambah = new JButton("Tambah");
    private JButton btnUbah = new JButton("Ubah");
    private JButton btnHapus = new JButton("Hapus");
    private JButton btnBersih = new JButton("Bersihkan");

    public PanelMaster(String namaTabel, String[] kolom, String[] label, Object[] pilihan) throws SQLException {
        this.namaTabel = namaTabel;
        this.kolom = kolom;
        this.label = label;
        this.pilihan = pilihan;
        setLayout(new BorderLayout());

        int baris = (kolom.length + 1) / 2;
        JPanel form = new JPanel(null);
        form.setPreferredSize(new Dimension(900, baris * 35 + 70));
        input = new JComponent[kolom.length];
        for (int i = 0; i < kolom.length; i++) {
            int x = 20 + (i % 2) * 450;
            int y = 15 + (i / 2) * 35;
            taruh(form, new JLabel(label[i]), x, y, 140, 25);
            if (pilihan[i] == null) {
                input[i] = new JTextField();
            } else {
                input[i] = new JComboBox<String>();
            }
            taruh(form, input[i], x + 145, y, 250, 25);
        }
        int yTombol = baris * 35 + 25;
        taruh(form, btnTambah, 20, yTombol, 100, 28);
        taruh(form, btnUbah, 130, yTombol, 100, 28);
        taruh(form, btnHapus, 240, yTombol, 100, 28);
        taruh(form, btnBersih, 350, yTombol, 110, 28);

        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(form, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        tabel.getSelectionModel().addListSelectionListener(new javax.swing.event.ListSelectionListener() {
            public void valueChanged(javax.swing.event.ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) isiFormDariTabel();
            }
        });
        btnTambah.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { tambah(); }
        });
        btnUbah.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { ubah(); }
        });
        btnHapus.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { hapus(); }
        });
        btnBersih.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { bersihkan(); }
        });
    }

    protected void sesudahTambah(String[] v) throws SQLException { }
    protected void sesudahUbah(String[] v) throws SQLException { }
    protected void sesudahHapus(String pk) throws SQLException { }

    public void muat() {
        for (int i = 0; i < kolom.length; i++) {
            if (pilihan[i] == null) continue;
            @SuppressWarnings("unchecked")
            JComboBox<String> c = (JComboBox<String>) input[i];
            c.removeAllItems();
            try {
                String[] item = (pilihan[i] instanceof String[]) ? (String[]) pilihan[i]
                        : Util.daftar((String) pilihan[i]);
                for (int j = 0; j < item.length; j++) c.addItem(item[j]);
            } catch (SQLException ex) {
                Util.pesanError(this, ex);
            }
        }
        isiTabel(tabel, "SELECT " + String.join(",", kolom) + " FROM " + namaTabel + " ORDER BY " + kolom[0]);
        bersihkan();
    }

    private String[] ambilNilai() {
        String[] v = new String[kolom.length];
        for (int i = 0; i < kolom.length; i++) {
            if (input[i] instanceof JTextField) {
                v[i] = ((JTextField) input[i]).getText().trim();
            } else {
                Object o = ((JComboBox<?>) input[i]).getSelectedItem();
                v[i] = (o == null) ? "" : o.toString();
            }
            if (v[i].isEmpty()) v[i] = null;
        }
        return v;
    }

    private void isiFormDariTabel() {
        int r = tabel.getSelectedRow();
        if (r < 0) return;
        for (int i = 0; i < kolom.length; i++) {
            Object o = tabel.getValueAt(r, i);
            String s = (o == null) ? "" : o.toString();
            if (input[i] instanceof JTextField) ((JTextField) input[i]).setText(s);
            else ((JComboBox<?>) input[i]).setSelectedItem(s);
        }
        input[0].setEnabled(false);
    }

    private void bersihkan() {
        tabel.clearSelection();
        for (int i = 0; i < kolom.length; i++) {
            if (input[i] instanceof JTextField) ((JTextField) input[i]).setText("");
            else if (((JComboBox<?>) input[i]).getItemCount() > 0) ((JComboBox<?>) input[i]).setSelectedIndex(0);
        }
        input[0].setEnabled(true);
    }

    private void tambah() {
        String[] v = ambilNilai();
        if (v[0] == null) {
            Util.peringatan(this, label[0] + " (primary key) wajib diisi");
            return;
        }
        StringBuilder tanda = new StringBuilder("?");
        for (int i = 1; i < kolom.length; i++) tanda.append(",?");
        try {
            Util.exec("INSERT INTO " + namaTabel + " (" + String.join(",", kolom) + ") VALUES (" + tanda + ")", (Object[]) v);
            sesudahTambah(v);
            Util.info(this, "Data berhasil ditambahkan");
            muat();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void ubah() {
        if (tabel.getSelectedRow() < 0) {
            Util.peringatan(this, "Pilih data di tabel terlebih dulu");
            return;
        }
        String[] v = ambilNilai();
        StringBuilder set = new StringBuilder();
        Object[] p = new Object[kolom.length];
        for (int i = 1; i < kolom.length; i++) {
            if (i > 1) set.append(",");
            set.append(kolom[i]).append("=?");
            p[i - 1] = v[i];
        }
        p[kolom.length - 1] = v[0];
        try {
            Util.exec("UPDATE " + namaTabel + " SET " + set + " WHERE " + kolom[0] + "=?", p);
            sesudahUbah(v);
            Util.info(this, "Data berhasil diubah");
            muat();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void hapus() {
        int r = tabel.getSelectedRow();
        if (r < 0) {
            Util.peringatan(this, "Pilih data di tabel terlebih dulu");
            return;
        }
        String pk = tabel.getValueAt(r, 0).toString();
        if (JOptionPane.showConfirmDialog(this, "Hapus data " + pk + " ?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            Util.exec("DELETE FROM " + namaTabel + " WHERE " + kolom[0] + "=?", pk);
            sesudahHapus(pk);
            muat();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class FormLogin extends JFrame implements ActionListener {
    private JPanel panel = new JPanel();
    private JTextField txtID = new JTextField();
    private JPasswordField txtPassword = new JPasswordField();
    private JButton btnLogin = new JButton("Login");
    private JButton btnRegister = new JButton("Register");
    private JButton btnKeluar = new JButton("Keluar");

    public FormLogin() {
        super("SIAKAD - Login");
        panel.setLayout(null);
        setSize(380, 300);
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel judul = new JLabel("SISTEM INFORMASI AKADEMIK", SwingConstants.CENTER);
        judul.setFont(judul.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        judul.setBounds(10, 30, 350, 25);
        panel.add(judul);

        JLabel lblID = new JLabel("ID User / NIM / NIDN");
        lblID.setBounds(40, 90, 130, 25);
        txtID.setBounds(170, 90, 160, 25);
        JLabel lblPass = new JLabel("Password");
        lblPass.setBounds(40, 125, 130, 25);
        txtPassword.setBounds(170, 125, 160, 25);
        panel.add(lblID);
        panel.add(txtID);
        panel.add(lblPass);
        panel.add(txtPassword);

        btnLogin.setBounds(40, 175, 90, 30);
        btnRegister.setBounds(140, 175, 90, 30);
        btnKeluar.setBounds(240, 175, 90, 30);
        panel.add(btnLogin);
        panel.add(btnRegister);
        panel.add(btnKeluar);

        JLabel info = new JLabel("Belum punya akun? Klik Register (khusus mahasiswa baru)", SwingConstants.CENTER);
        info.setBounds(10, 220, 350, 20);
        panel.add(info);

        btnLogin.addActionListener(this);
        btnRegister.addActionListener(this);
        btnKeluar.addActionListener(this);
        txtPassword.addActionListener(this);
        getRootPane().setDefaultButton(btnLogin);

        getContentPane().add(panel);
        setVisible(true);
    }

    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();
        if (src == btnKeluar) {
            System.exit(0);
        } else if (src == btnRegister) {
            new FormRegister(this);
        } else {
            prosesLogin();
        }
    }

    private void prosesLogin() {
        String id = txtID.getText().trim();
        String pass = new String(txtPassword.getPassword());
        if (id.isEmpty() || pass.isEmpty()) {
            Util.peringatan(this, "ID User dan password harus diisi");
            return;
        }
        String sql = "SELECT nama_user, hak_akses, status_akun FROM tb_user WHERE id_user=? AND password=?";
        try (Connection cn = Koneksi.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setString(1, id);
                ps.setString(2, Util.hash(pass));
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        JOptionPane.showMessageDialog(this, "ID User atau password salah",
                                "Login Gagal", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    String status = rs.getString("status_akun");
                    if (status.equals("PENDING")) {
                        Util.info(this, "Akun Anda masih menunggu verifikasi admin.\nSilakan coba login lagi nanti.");
                        return;
                    }
                    if (status.equals("DITOLAK")) {
                        Util.peringatan(this, "Verifikasi akun GAGAL (data atau berkas ditolak admin).\n"
                                + "Silakan Register ulang dengan data yang benar.");
                        return;
                    }
                    Session.id = id;
                    Session.nama = rs.getString("nama_user");
                    Session.role = rs.getString("hak_akses");
                }
            }
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
            return;
        }
        dispose();
        new FormUtama();
    }
}

class FormRegister extends JDialog implements ActionListener {
    private JPanel panel = new JPanel();
    private JTextField txtNim = new JTextField();
    private JTextField txtNama = new JTextField();
    private JPasswordField txtPass = new JPasswordField();
    private JPasswordField txtPass2 = new JPasswordField();
    private JComboBox<String> cmbProdi = new JComboBox<String>(Util.PRODI);
    private JTextField txtAngkatan = new JTextField("2026");
    private JTextField txtAlamat = new JTextField();
    private JTextField txtHp = new JTextField();
    private JComboBox<String> cmbWali = new JComboBox<String>();
    private JTextField txtBerkas = new JTextField();
    private JButton btnPilih = new JButton("Pilih...");
    private JButton btnDaftar = new JButton("Daftar");
    private JButton btnBatal = new JButton("Batal");
    private File fileBerkas = null;
    private String[] daftarNidn = new String[0];

    public FormRegister(JFrame induk) {
        super(induk, "Registrasi Akun Baru", true);
        panel.setLayout(null);
        setSize(460, 520);
        setLocationRelativeTo(induk);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        String[] label = {"NIM", "Nama Lengkap", "Password", "Ulangi Password", "Program Studi",
                "Angkatan", "Alamat", "No. HP", "Dosen Wali", "Berkas (KTP/Ijazah)"};
        JComponent[] isi = {txtNim, txtNama, txtPass, txtPass2, cmbProdi, txtAngkatan, txtAlamat, txtHp, cmbWali, txtBerkas};
        for (int i = 0; i < label.length; i++) {
            JLabel l = new JLabel(label[i]);
            l.setBounds(25, 25 + i * 38, 140, 25);
            panel.add(l);
            isi[i].setBounds(170, 25 + i * 38, 250, 25);
            panel.add(isi[i]);
        }
        txtBerkas.setEditable(false);
        txtBerkas.setBounds(170, 25 + 9 * 38, 170, 25);
        btnPilih.setBounds(345, 25 + 9 * 38, 75, 25);
        btnDaftar.setBounds(120, 430, 100, 32);
        btnBatal.setBounds(230, 430, 100, 32);
        panel.add(btnPilih);
        panel.add(btnDaftar);
        panel.add(btnBatal);

        try {
            daftarNidn = Util.daftar("SELECT nidn FROM tb_dosen ORDER BY nidn");
            String[] nama = Util.daftar("SELECT nama FROM tb_dosen ORDER BY nidn");
            for (int i = 0; i < daftarNidn.length; i++) cmbWali.addItem(daftarNidn[i] + " - " + nama[i]);
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }

        btnPilih.addActionListener(this);
        btnDaftar.addActionListener(this);
        btnBatal.addActionListener(this);
        getContentPane().add(panel);
        setVisible(true);
    }

    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();
        if (src == btnBatal) {
            dispose();
        } else if (src == btnPilih) {
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                fileBerkas = fc.getSelectedFile();
                txtBerkas.setText(fileBerkas.getName());
            }
        } else {
            daftar();
        }
    }

    private void daftar() {
        String nim = txtNim.getText().trim();
        String nama = txtNama.getText().trim();
        String pass = new String(txtPass.getPassword());
        String pass2 = new String(txtPass2.getPassword());

        if (nim.isEmpty() || nama.isEmpty() || pass.isEmpty() || fileBerkas == null) {
            Util.peringatan(this, "NIM, nama, password, dan berkas wajib diisi");
            return;
        }
        if (!nim.matches("[0-9]+")) {
            Util.peringatan(this, "NIM hanya boleh angka");
            return;
        }
        if (pass.length() < 6) {
            Util.peringatan(this, "Password minimal 6 karakter");
            return;
        }
        if (!pass.equals(pass2)) {
            Util.peringatan(this, "Password dan ulangi password tidak sama");
            return;
        }
        int angkatan;
        try {
            angkatan = Integer.parseInt(txtAngkatan.getText().trim());
        } catch (NumberFormatException ex) {
            Util.peringatan(this, "Angkatan harus berupa angka");
            return;
        }

        try {
            String status = Util.scalar("SELECT status_akun FROM tb_user WHERE id_user=?", nim);
            if (status != null && !status.equals("DITOLAK")) {
                Util.peringatan(this, "NIM sudah terdaftar");
                return;
            }
            String namaBerkas = nim + "_" + fileBerkas.getName();
            try {
                Files.createDirectories(Paths.get("berkas"));
                Files.copy(fileBerkas.toPath(), Paths.get("berkas", namaBerkas), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ex) {
                Util.peringatan(this, "Berkas tidak dapat disalin, hanya nama berkas yang disimpan");
            }
            String nidnWali = daftarNidn.length > 0 ? daftarNidn[cmbWali.getSelectedIndex()] : null;

            try (Connection cn = Koneksi.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    if (status != null) {
                        try (PreparedStatement d1 = cn.prepareStatement("DELETE FROM tb_mahasiswa WHERE nim=?");
                             PreparedStatement d2 = cn.prepareStatement("DELETE FROM tb_user WHERE id_user=?")) {
                            d1.setString(1, nim);
                            d1.executeUpdate();
                            d2.setString(1, nim);
                            d2.executeUpdate();
                        }
                    }
                    try (PreparedStatement p1 = cn.prepareStatement(
                            "INSERT INTO tb_user VALUES (?,?,?,'MAHASISWA','PENDING')");
                         PreparedStatement p2 = cn.prepareStatement(
                            "INSERT INTO tb_mahasiswa VALUES (?,?,?,?,?,?,?,?)")) {
                        p1.setString(1, nim);
                        p1.setString(2, nama);
                        p1.setString(3, Util.hash(pass));
                        p1.executeUpdate();
                        p2.setString(1, nim);
                        p2.setString(2, nama);
                        p2.setString(3, cmbProdi.getSelectedItem().toString());
                        p2.setInt(4, angkatan);
                        p2.setString(5, txtAlamat.getText().trim());
                        p2.setString(6, txtHp.getText().trim());
                        p2.setString(7, namaBerkas);
                        p2.setString(8, nidnWali);
                        p2.executeUpdate();
                    }
                    cn.commit();
                } catch (SQLException ex) {
                    cn.rollback();
                    throw ex;
                }
            }
            Util.info(this, "Registrasi berhasil.\nAkun Anda akan diverifikasi oleh admin sebelum bisa login.");
            dispose();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class FormUtama extends JFrame {
    private JTabbedPane tab = new JTabbedPane();
    private JLabel lblJam = new JLabel();
    private JLabel lblUser = new JLabel();

    public FormUtama() {
        super("SIAKAD - Sistem Informasi Akademik");
        setSize(1020, 680);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JMenuBar bar = new JMenuBar();
        JMenu mnFile = new JMenu("File");
        JMenuItem miLogout = new JMenuItem("Logout");
        JMenuItem miKeluar = new JMenuItem("Keluar");
        mnFile.add(miLogout);
        mnFile.add(miKeluar);
        bar.add(mnFile);
        setJMenuBar(bar);
        miLogout.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                Session.bersihkan();
                dispose();
                new FormLogin();
            }
        });
        miKeluar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { System.exit(0); }
        });

        try {
            if (Session.role.equals("ADMIN")) {
                tab.addTab("Verifikasi Akun", new PanelVerifikasi());
                tab.addTab("Data Mahasiswa", buatMasterMahasiswa());
                tab.addTab("Data Dosen", buatMasterDosen());
                tab.addTab("Data Mata Kuliah", buatMasterMatkul());
                tab.addTab("Pembayaran", new PanelPembayaran());
                tab.addTab("Laporan Bulanan", new PanelLaporan());
            } else if (Session.role.equals("DOSEN")) {
                tab.addTab("Persetujuan KRS", new PanelApprovalKRS());
                tab.addTab("Absensi", new PanelAbsensiDosen());
                tab.addTab("Input Nilai (UTS/UAS)", new PanelNilaiDosen());
            } else {
                tab.addTab("Pembayaran", new PanelPembayaran());
                tab.addTab("KRS", new PanelKRS());
                tab.addTab("Absensi", new PanelAbsensiMhs());
                tab.addTab("KHS & Transkrip", new PanelKHS());
            }
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }

        tab.addChangeListener(new javax.swing.event.ChangeListener() {
            public void stateChanged(javax.swing.event.ChangeEvent e) { muatTabAktif(); }
        });

        JPanel status = new JPanel(new BorderLayout());
        lblUser.setText("  Login sebagai: " + Session.nama + " (" + Session.role + ")");
        lblJam.setText("");
        status.add(lblUser, BorderLayout.WEST);
        status.add(lblJam, BorderLayout.EAST);
        status.setBorder(BorderFactory.createEtchedBorder());

        getContentPane().add(tab, BorderLayout.CENTER);
        getContentPane().add(status, BorderLayout.SOUTH);

        Thread jam = new Thread(new Runnable() {
            public void run() {
                SimpleDateFormat f = new SimpleDateFormat("dd MMMM yyyy  HH:mm:ss  ");
                while (true) {
                    final String waktu = f.format(new Date());
                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() { lblJam.setText(waktu); }
                    });
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ex) {
                        break;
                    }
                }
            }
        });
        jam.setDaemon(true);
        jam.start();

        muatTabAktif();
        setVisible(true);
    }

    private void muatTabAktif() {
        Component c = tab.getSelectedComponent();
        if (c instanceof PanelDasar) ((PanelDasar) c).muat();
    }

    private PanelMaster buatMasterMahasiswa() throws SQLException {
        String[] kolom = {"nim", "nama", "prodi", "angkatan", "alamat", "no_hp", "berkas", "nidn_wali"};
        String[] label = {"NIM", "Nama", "Program Studi", "Angkatan", "Alamat", "No. HP", "Berkas", "NIDN Wali"};
        Object[] pilihan = {null, null, Util.PRODI, null, null, null, null, "SELECT nidn FROM tb_dosen ORDER BY nidn"};
        return new PanelMaster("tb_mahasiswa", kolom, label, pilihan) {
            protected void sesudahTambah(String[] v) throws SQLException {
                Util.exec("INSERT INTO tb_user VALUES (?,?,?,'MAHASISWA','AKTIF')", v[0], v[1], Util.hash("mhs123"));
            }
            protected void sesudahUbah(String[] v) throws SQLException {
                Util.exec("UPDATE tb_user SET nama_user=? WHERE id_user=?", v[1], v[0]);
            }
            protected void sesudahHapus(String pk) throws SQLException {
                Util.exec("DELETE FROM tb_user WHERE id_user=?", pk);
            }
        };
    }

    private PanelMaster buatMasterDosen() throws SQLException {
        String[] kolom = {"nidn", "nama", "email"};
        String[] label = {"NIDN", "Nama Dosen", "Email"};
        Object[] pilihan = {null, null, null};
        return new PanelMaster("tb_dosen", kolom, label, pilihan) {
            protected void sesudahTambah(String[] v) throws SQLException {
                Util.exec("INSERT INTO tb_user VALUES (?,?,?,'DOSEN','AKTIF')", v[0], v[1], Util.hash("dosen123"));
            }
            protected void sesudahUbah(String[] v) throws SQLException {
                Util.exec("UPDATE tb_user SET nama_user=? WHERE id_user=?", v[1], v[0]);
            }
            protected void sesudahHapus(String pk) throws SQLException {
                Util.exec("DELETE FROM tb_user WHERE id_user=?", pk);
            }
        };
    }

    private PanelMaster buatMasterMatkul() throws SQLException {
        String[] kolom = {"kode_mk", "nama_mk", "sks", "semester", "nidn"};
        String[] label = {"Kode MK", "Nama Mata Kuliah", "SKS", "Semester", "Dosen Pengampu (NIDN)"};
        Object[] pilihan = {null, null, null, null, "SELECT nidn FROM tb_dosen ORDER BY nidn"};
        return new PanelMaster("tb_matakuliah", kolom, label, pilihan);
    }
}

class PanelVerifikasi extends PanelDasar {
    private JTable tabel = new JTable();
    private JButton btnAktif = new JButton("Aktifkan Akun");
    private JButton btnTolak = new JButton("Tolak (Gagal)");
    private JButton btnMuat = new JButton("Refresh");

    public PanelVerifikasi() {
        setLayout(new BorderLayout());
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        atas.add(new JLabel("Verifikasi data diri dan berkas mahasiswa baru:"));
        atas.add(btnAktif);
        atas.add(btnTolak);
        atas.add(btnMuat);
        add(atas, BorderLayout.NORTH);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        btnAktif.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { ubahStatus("AKTIF"); }
        });
        btnTolak.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { ubahStatus("DITOLAK"); }
        });
        btnMuat.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { muat(); }
        });
    }

    public void muat() {
        isiTabel(tabel, "SELECT u.id_user AS NIM, m.nama AS Nama, m.prodi AS Prodi, m.angkatan AS Angkatan, "
                + "m.berkas AS Berkas, u.status_akun AS Status FROM tb_user u "
                + "JOIN tb_mahasiswa m ON m.nim=u.id_user WHERE u.hak_akses='MAHASISWA' "
                + "ORDER BY FIELD(u.status_akun,'PENDING','DITOLAK','AKTIF'), u.id_user");
    }

    private void ubahStatus(String status) {
        int r = tabel.getSelectedRow();
        if (r < 0) {
            Util.peringatan(this, "Pilih akun mahasiswa di tabel");
            return;
        }
        String nim = tabel.getValueAt(r, 0).toString();
        try {
            Util.exec("UPDATE tb_user SET status_akun=? WHERE id_user=?", status, nim);
            Util.info(this, "Status akun " + nim + " menjadi " + status);
            muat();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class PanelPembayaran extends PanelDasar {
    private boolean admin = Session.role.equals("ADMIN");
    private JLabel lblStatus = new JLabel(" ");
    private JTextField txtNim = new JTextField();
    private JComboBox<String> cmbJenis = new JComboBox<String>(Util.JENIS_BAYAR);
    private JTextField txtJumlah = new JTextField("2500000");
    private JButton btnBayar = new JButton("Bayar");
    private JTable tabel = new JTable();

    public PanelPembayaran() {
        setLayout(new BorderLayout());
        JPanel form = new JPanel(null);
        form.setPreferredSize(new Dimension(900, 120));
        taruh(form, lblStatus, 20, 10, 800, 25);
        taruh(form, new JLabel("NIM"), 20, 50, 80, 25);
        taruh(form, txtNim, 100, 50, 130, 25);
        taruh(form, new JLabel("Jenis"), 250, 50, 50, 25);
        taruh(form, cmbJenis, 300, 50, 80, 25);
        taruh(form, new JLabel("Jumlah (Rp)"), 400, 50, 80, 25);
        taruh(form, txtJumlah, 480, 50, 120, 25);
        taruh(form, btnBayar, 620, 48, 100, 28);
        txtNim.setText(admin ? "" : Session.id);
        txtNim.setEditable(admin);
        add(form, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        btnBayar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { bayar(); }
        });
    }

    public void muat() {
        try {
            if (admin) {
                lblStatus.setText("Pencatatan pembayaran SPP/UKT periode " + Util.PERIODE);
                isiTabel(tabel, "SELECT p.id_bayar AS ID, p.nim AS NIM, m.nama AS Nama, p.periode AS Periode, "
                        + "p.jenis AS Jenis, p.jumlah AS Jumlah, p.tgl_bayar AS Tanggal "
                        + "FROM tb_pembayaran p JOIN tb_mahasiswa m ON m.nim=p.nim ORDER BY p.id_bayar DESC");
            } else {
                boolean lunas = Util.sudahBayar(Session.id);
                lblStatus.setText("Status keuangan periode " + Util.PERIODE + " : "
                        + (lunas ? "SUDAH BAYAR (silakan isi KRS)" : "BELUM BAYAR (wajib bayar SPP/UKT sebelum isi KRS)"));
                lblStatus.setForeground(lunas ? new Color(0, 120, 0) : Color.RED);
                isiTabel(tabel, "SELECT id_bayar AS ID, periode AS Periode, jenis AS Jenis, jumlah AS Jumlah, "
                        + "tgl_bayar AS Tanggal FROM tb_pembayaran WHERE nim=? ORDER BY id_bayar DESC", Session.id);
            }
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void bayar() {
        String nim = txtNim.getText().trim();
        int jumlah;
        try {
            jumlah = Integer.parseInt(txtJumlah.getText().trim());
            if (jumlah <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            Util.peringatan(this, "Jumlah harus angka lebih dari 0");
            return;
        }
        if (nim.isEmpty()) {
            Util.peringatan(this, "NIM wajib diisi");
            return;
        }
        try {
            if (Util.scalar("SELECT nim FROM tb_mahasiswa WHERE nim=?", nim) == null) {
                Util.peringatan(this, "NIM tidak ditemukan");
                return;
            }
            if (Util.sudahBayar(nim)) {
                Util.info(this, "Mahasiswa ini sudah membayar untuk periode " + Util.PERIODE);
                return;
            }
            Util.exec("INSERT INTO tb_pembayaran (nim,periode,jenis,jumlah,tgl_bayar) VALUES (?,?,?,?,CURDATE())",
                    nim, Util.PERIODE, cmbJenis.getSelectedItem().toString(), jumlah);
            Util.info(this, "Pembayaran " + Util.rupiah(jumlah) + " berhasil dicatat");
            muat();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class PanelKRS extends PanelDasar {
    private static final int MAKS_SKS = 24;
    private JLabel lblKeu = new JLabel(" ");
    private JLabel lblKrs = new JLabel(" ");
    private JTable tblMk = new JTable();
    private JTable tblKrs = new JTable();
    private JButton btnAjukan = new JButton("Ajukan KRS");
    private JButton btnCetak = new JButton("Cetak KRS");
    private String statusKrs = null;

    public PanelKRS() {
        setLayout(new BorderLayout());
        JPanel atas = new JPanel(new GridLayout(2, 1));
        atas.add(lblKeu);
        atas.add(lblKrs);
        add(atas, BorderLayout.NORTH);

        JPanel tengah = new JPanel(new GridLayout(2, 1));
        JPanel p1 = new JPanel(new BorderLayout());
        JPanel bar1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar1.add(new JLabel("Pilih mata kuliah (tahan Ctrl untuk memilih lebih dari satu), maks " + MAKS_SKS + " SKS:"));
        bar1.add(btnAjukan);
        p1.add(bar1, BorderLayout.NORTH);
        tblMk.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        p1.add(new JScrollPane(tblMk), BorderLayout.CENTER);

        JPanel p2 = new JPanel(new BorderLayout());
        JPanel bar2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar2.add(new JLabel("KRS saya periode " + Util.PERIODE + ":"));
        bar2.add(btnCetak);
        p2.add(bar2, BorderLayout.NORTH);
        p2.add(new JScrollPane(tblKrs), BorderLayout.CENTER);
        tengah.add(p1);
        tengah.add(p2);
        add(tengah, BorderLayout.CENTER);

        btnAjukan.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { ajukan(); }
        });
        btnCetak.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { cetak(); }
        });
    }

    public void muat() {
        try {
            boolean lunas = Util.sudahBayar(Session.id);
            lblKeu.setText("  Status keuangan: " + (lunas ? "SUDAH BAYAR" : "BELUM BAYAR, bayar dulu di menu Pembayaran"));
            lblKeu.setForeground(lunas ? new Color(0, 120, 0) : Color.RED);
            statusKrs = Util.scalar("SELECT status FROM tb_krs WHERE nim=? AND periode=? ORDER BY id_krs DESC LIMIT 1",
                    Session.id, Util.PERIODE);
            if (statusKrs == null) lblKrs.setText("  Status KRS: belum mengisi");
            else if (statusKrs.equals("DIAJUKAN")) lblKrs.setText("  Status KRS: DIAJUKAN, menunggu persetujuan dosen wali");
            else if (statusKrs.equals("DISETUJUI")) lblKrs.setText("  Status KRS: DISETUJUI (KRS aktif, boleh dicetak)");
            else lblKrs.setText("  Status KRS: DITOLAK dosen wali, silakan isi ulang");
            btnCetak.setEnabled(statusKrs != null && statusKrs.equals("DISETUJUI"));
            btnAjukan.setEnabled(lunas && (statusKrs == null || statusKrs.equals("DITOLAK")));

            isiTabel(tblMk, "SELECT mk.kode_mk AS Kode, mk.nama_mk AS `Mata Kuliah`, mk.sks AS SKS, "
                    + "mk.semester AS Semester, d.nama AS Dosen FROM tb_matakuliah mk "
                    + "LEFT JOIN tb_dosen d ON d.nidn=mk.nidn ORDER BY mk.kode_mk");
            isiTabel(tblKrs, "SELECT mk.kode_mk AS Kode, mk.nama_mk AS `Mata Kuliah`, mk.sks AS SKS, k.status AS Status "
                    + "FROM tb_krs k JOIN tb_krs_detail kd ON kd.id_krs=k.id_krs "
                    + "JOIN tb_matakuliah mk ON mk.kode_mk=kd.kode_mk "
                    + "WHERE k.id_krs=(SELECT MAX(id_krs) FROM tb_krs WHERE nim=? AND periode=?) ORDER BY mk.kode_mk",
                    Session.id, Util.PERIODE);
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void ajukan() {
        int[] baris = tblMk.getSelectedRows();
        if (baris.length == 0) {
            Util.peringatan(this, "Pilih minimal satu mata kuliah");
            return;
        }
        int totalSks = 0;
        for (int i = 0; i < baris.length; i++) {
            totalSks += Integer.parseInt(tblMk.getValueAt(baris[i], 2).toString());
        }
        if (totalSks > MAKS_SKS) {
            Util.peringatan(this, "Total SKS " + totalSks + " melebihi batas " + MAKS_SKS + " SKS");
            return;
        }
        try (Connection cn = Koneksi.getConnection()) {
            cn.setAutoCommit(false);
            try {
                int idKrs;
                try (PreparedStatement p = cn.prepareStatement(
                        "INSERT INTO tb_krs (nim,periode,tgl_isi,status) VALUES (?,?,CURDATE(),'DIAJUKAN')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    p.setString(1, Session.id);
                    p.setString(2, Util.PERIODE);
                    p.executeUpdate();
                    try (ResultSet rs = p.getGeneratedKeys()) {
                        rs.next();
                        idKrs = rs.getInt(1);
                    }
                }
                try (PreparedStatement p = cn.prepareStatement("INSERT INTO tb_krs_detail VALUES (?,?)")) {
                    for (int i = 0; i < baris.length; i++) {
                        p.setInt(1, idKrs);
                        p.setString(2, tblMk.getValueAt(baris[i], 0).toString());
                        p.executeUpdate();
                    }
                }
                cn.commit();
            } catch (SQLException ex) {
                cn.rollback();
                throw ex;
            }
            Util.info(this, "KRS (" + totalSks + " SKS) berhasil diajukan ke dosen wali");
            muat();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void cetak() {
        try {
            String wali = Util.scalar("SELECT d.nama FROM tb_mahasiswa m JOIN tb_dosen d ON d.nidn=m.nidn_wali WHERE m.nim=?", Session.id);
            String prodi = Util.scalar("SELECT prodi FROM tb_mahasiswa WHERE nim=?", Session.id);
            DefaultTableModel m = (DefaultTableModel) tblKrs.getModel();
            StringBuilder sb = new StringBuilder();
            sb.append("==================================================\n");
            sb.append("          KARTU RENCANA STUDI (KRS)\n");
            sb.append("==================================================\n");
            sb.append("NIM         : ").append(Session.id).append("\n");
            sb.append("Nama        : ").append(Session.nama).append("\n");
            sb.append("Prodi       : ").append(prodi).append("\n");
            sb.append("Periode     : ").append(Util.PERIODE).append("\n");
            sb.append("Dosen Wali  : ").append(wali).append("\n");
            sb.append("--------------------------------------------------\n");
            sb.append(String.format("%-4s %-8s %-30s %s\n", "No", "Kode", "Mata Kuliah", "SKS"));
            int total = 0;
            for (int i = 0; i < m.getRowCount(); i++) {
                int sks = Integer.parseInt(m.getValueAt(i, 2).toString());
                total += sks;
                sb.append(String.format("%-4d %-8s %-30s %d\n", i + 1, m.getValueAt(i, 0), m.getValueAt(i, 1), sks));
            }
            sb.append("--------------------------------------------------\n");
            sb.append("Total SKS   : ").append(total).append("\n");
            sb.append("Status      : KRS AKTIF (disetujui dosen wali)\n");
            Util.tampilCetak(this, "Cetak KRS", sb.toString(), "KRS_" + Session.id + ".txt");
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class PanelApprovalKRS extends PanelDasar {
    private JTable tblKrs = new JTable();
    private JTable tblDetail = new JTable();
    private JButton btnSetuju = new JButton("Setujui");
    private JButton btnTolak = new JButton("Tolak");
    private JButton btnMuat = new JButton("Refresh");

    public PanelApprovalKRS() {
        setLayout(new BorderLayout());
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        atas.add(new JLabel("KRS mahasiswa bimbingan Anda (pilih baris untuk melihat detail):"));
        atas.add(btnSetuju);
        atas.add(btnTolak);
        atas.add(btnMuat);
        add(atas, BorderLayout.NORTH);

        tblKrs.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tblKrs), new JScrollPane(tblDetail));
        split.setDividerLocation(250);
        add(split, BorderLayout.CENTER);

        tblKrs.getSelectionModel().addListSelectionListener(new javax.swing.event.ListSelectionListener() {
            public void valueChanged(javax.swing.event.ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) lihatDetail();
            }
        });
        btnSetuju.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { putuskan("DISETUJUI"); }
        });
        btnTolak.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { putuskan("DITOLAK"); }
        });
        btnMuat.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { muat(); }
        });
    }

    public void muat() {
        isiTabel(tblKrs, "SELECT k.id_krs AS `ID KRS`, k.nim AS NIM, m.nama AS Nama, k.periode AS Periode, "
                + "k.tgl_isi AS Tanggal, (SELECT SUM(mk.sks) FROM tb_krs_detail kd JOIN tb_matakuliah mk "
                + "ON mk.kode_mk=kd.kode_mk WHERE kd.id_krs=k.id_krs) AS `Total SKS`, k.status AS Status "
                + "FROM tb_krs k JOIN tb_mahasiswa m ON m.nim=k.nim WHERE m.nidn_wali=? "
                + "ORDER BY FIELD(k.status,'DIAJUKAN','DITOLAK','DISETUJUI'), k.id_krs DESC", Session.id);
        tblDetail.setModel(new javax.swing.table.DefaultTableModel());
    }

    private void lihatDetail() {
        int r = tblKrs.getSelectedRow();
        if (r < 0) return;
        isiTabel(tblDetail, "SELECT mk.kode_mk AS Kode, mk.nama_mk AS `Mata Kuliah`, mk.sks AS SKS "
                + "FROM tb_krs_detail kd JOIN tb_matakuliah mk ON mk.kode_mk=kd.kode_mk WHERE kd.id_krs=?",
                Integer.parseInt(tblKrs.getValueAt(r, 0).toString()));
    }

    private void putuskan(String status) {
        int r = tblKrs.getSelectedRow();
        if (r < 0) {
            Util.peringatan(this, "Pilih KRS di tabel");
            return;
        }
        if (!tblKrs.getValueAt(r, 6).toString().equals("DIAJUKAN")) {
            Util.info(this, "Hanya KRS berstatus DIAJUKAN yang bisa diproses");
            return;
        }
        try {
            Util.exec("UPDATE tb_krs SET status=? WHERE id_krs=?", status, Integer.parseInt(tblKrs.getValueAt(r, 0).toString()));
            Util.info(this, "KRS " + (status.equals("DISETUJUI") ? "disetujui" : "ditolak, mahasiswa harus mengisi ulang"));
            muat();
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class PanelAbsensiDosen extends PanelDasar {
    private JComboBox<String> cmbMk = new JComboBox<String>();
    private JSpinner spnPertemuan = new JSpinner(new SpinnerNumberModel(1, 1, 16, 1));
    private JTextField txtTanggal = new JTextField(new java.sql.Date(System.currentTimeMillis()).toString());
    private JButton btnMuat = new JButton("Muat Mahasiswa");
    private JButton btnSimpan = new JButton("Simpan Absensi");
    private JTable tblInput = new JTable();
    private JTable tblRekap = new JTable();

    public PanelAbsensiDosen() {
        setLayout(new BorderLayout());
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        atas.add(new JLabel("Mata kuliah:"));
        atas.add(cmbMk);
        atas.add(new JLabel("Pertemuan ke:"));
        atas.add(spnPertemuan);
        atas.add(new JLabel("Tanggal (yyyy-mm-dd):"));
        txtTanggal.setColumns(9);
        atas.add(txtTanggal);
        atas.add(btnMuat);
        atas.add(btnSimpan);
        add(atas, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tblInput), new JScrollPane(tblRekap));
        split.setDividerLocation(260);
        add(split, BorderLayout.CENTER);

        btnMuat.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { muatMahasiswa(); }
        });
        btnSimpan.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { simpan(); }
        });
    }

    public void muat() {
        try {
            cmbMk.removeAllItems();
            String[] mk = Util.daftar("SELECT kode_mk FROM tb_matakuliah WHERE nidn=? ORDER BY kode_mk", Session.id);
            for (int i = 0; i < mk.length; i++) cmbMk.addItem(mk[i]);
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void muatMahasiswa() {
        if (cmbMk.getSelectedItem() == null) {
            Util.peringatan(this, "Anda belum mengampu mata kuliah");
            return;
        }
        String kode = cmbMk.getSelectedItem().toString();
        int pertemuan = ((Number) spnPertemuan.getValue()).intValue();
        try {
            DefaultTableModel m = new DefaultTableModel(new String[]{"NIM", "Nama", "Status"}, 0) {
                public boolean isCellEditable(int r, int c) { return c == 2; }
            };
            DefaultTableModel dasar = Util.tabel("SELECT DISTINCT m.nim, m.nama, COALESCE(a.status,'HADIR') "
                    + "FROM tb_krs k JOIN tb_krs_detail kd ON kd.id_krs=k.id_krs "
                    + "JOIN tb_mahasiswa m ON m.nim=k.nim "
                    + "LEFT JOIN tb_absensi a ON a.nim=m.nim AND a.kode_mk=kd.kode_mk AND a.pertemuan=? "
                    + "WHERE kd.kode_mk=? AND k.status='DISETUJUI' AND k.periode=? ORDER BY m.nim",
                    pertemuan, kode, Util.PERIODE);
            for (int i = 0; i < dasar.getRowCount(); i++) {
                m.addRow(new Object[]{dasar.getValueAt(i, 0), dasar.getValueAt(i, 1), dasar.getValueAt(i, 2)});
            }
            tblInput.setModel(m);
            tblInput.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(new JComboBox<String>(Util.STATUS_ABSEN)));
            if (m.getRowCount() == 0) Util.info(this, "Belum ada mahasiswa dengan KRS disetujui untuk mata kuliah ini");
            muatRekap(kode);
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void muatRekap(String kode) {
        isiTabel(tblRekap, "SELECT m.nim AS NIM, m.nama AS Nama, SUM(a.status='HADIR') AS Hadir, SUM(a.status='IZIN') AS Izin, "
                + "SUM(a.status='SAKIT') AS Sakit, SUM(a.status='ALPA') AS Alpa FROM tb_absensi a "
                + "JOIN tb_mahasiswa m ON m.nim=a.nim WHERE a.kode_mk=? GROUP BY m.nim, m.nama ORDER BY m.nim", kode);
    }

    private void simpan() {
        if (tblInput.getRowCount() == 0) {
            Util.peringatan(this, "Muat daftar mahasiswa dulu");
            return;
        }
        if (tblInput.isEditing()) tblInput.getCellEditor().stopCellEditing();
        java.sql.Date tgl;
        try {
            tgl = java.sql.Date.valueOf(txtTanggal.getText().trim());
        } catch (IllegalArgumentException ex) {
            Util.peringatan(this, "Format tanggal harus yyyy-mm-dd");
            return;
        }
        String kode = cmbMk.getSelectedItem().toString();
        int pertemuan = ((Number) spnPertemuan.getValue()).intValue();
        try {
            for (int i = 0; i < tblInput.getRowCount(); i++) {
                String nim = tblInput.getValueAt(i, 0).toString();
                Util.exec("DELETE FROM tb_absensi WHERE nim=? AND kode_mk=? AND pertemuan=?", nim, kode, pertemuan);
                Util.exec("INSERT INTO tb_absensi (nim,kode_mk,pertemuan,tanggal,status) VALUES (?,?,?,?,?)",
                        nim, kode, pertemuan, tgl, tblInput.getValueAt(i, 2).toString());
            }
            Util.info(this, "Absensi pertemuan " + pertemuan + " tersimpan");
            muatRekap(kode);
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class PanelAbsensiMhs extends PanelDasar {
    private JTable tblRekap = new JTable();
    private JTable tblDetail = new JTable();

    public PanelAbsensiMhs() {
        setLayout(new GridLayout(2, 1));
        JPanel p1 = new JPanel(new BorderLayout());
        p1.add(new JLabel("  Rekap kehadiran per mata kuliah"), BorderLayout.NORTH);
        p1.add(new JScrollPane(tblRekap), BorderLayout.CENTER);
        JPanel p2 = new JPanel(new BorderLayout());
        p2.add(new JLabel("  Riwayat absensi"), BorderLayout.NORTH);
        p2.add(new JScrollPane(tblDetail), BorderLayout.CENTER);
        add(p1);
        add(p2);
    }

    public void muat() {
        isiTabel(tblRekap, "SELECT a.kode_mk AS Kode, mk.nama_mk AS `Mata Kuliah`, SUM(a.status='HADIR') AS Hadir, "
                + "SUM(a.status='IZIN') AS Izin, SUM(a.status='SAKIT') AS Sakit, SUM(a.status='ALPA') AS Alpa, "
                + "COUNT(*) AS Pertemuan FROM tb_absensi a JOIN tb_matakuliah mk ON mk.kode_mk=a.kode_mk "
                + "WHERE a.nim=? GROUP BY a.kode_mk, mk.nama_mk", Session.id);
        isiTabel(tblDetail, "SELECT a.kode_mk AS Kode, mk.nama_mk AS `Mata Kuliah`, a.pertemuan AS `Pertemuan Ke`, "
                + "a.tanggal AS Tanggal, a.status AS Status FROM tb_absensi a "
                + "JOIN tb_matakuliah mk ON mk.kode_mk=a.kode_mk WHERE a.nim=? ORDER BY a.kode_mk, a.pertemuan", Session.id);
    }
}

class PanelNilaiDosen extends PanelDasar {
    private JComboBox<String> cmbMk = new JComboBox<String>();
    private JButton btnMuat = new JButton("Muat Mahasiswa");
    private JButton btnSimpan = new JButton("Simpan Nilai");
    private JTable tabel = new JTable();

    public PanelNilaiDosen() {
        setLayout(new BorderLayout());
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        atas.add(new JLabel("Mata kuliah:"));
        atas.add(cmbMk);
        atas.add(btnMuat);
        atas.add(btnSimpan);
        atas.add(new JLabel("  Bobot: Tugas 30%, UTS 30%, UAS 40%. Isi nilai 0-100."));
        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        btnMuat.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { muatMahasiswa(); }
        });
        btnSimpan.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { simpan(); }
        });
    }

    public void muat() {
        try {
            cmbMk.removeAllItems();
            String[] mk = Util.daftar("SELECT kode_mk FROM tb_matakuliah WHERE nidn=? ORDER BY kode_mk", Session.id);
            for (int i = 0; i < mk.length; i++) cmbMk.addItem(mk[i]);
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void muatMahasiswa() {
        if (cmbMk.getSelectedItem() == null) {
            Util.peringatan(this, "Anda belum mengampu mata kuliah");
            return;
        }
        String kode = cmbMk.getSelectedItem().toString();
        try {
            DefaultTableModel m = new DefaultTableModel(
                    new String[]{"NIM", "Nama", "Tugas", "UTS", "UAS", "Nilai Akhir", "Huruf"}, 0) {
                public boolean isCellEditable(int r, int c) { return c >= 2 && c <= 4; }
            };
            DefaultTableModel dasar = Util.tabel("SELECT DISTINCT m.nim, m.nama, COALESCE(n.tugas,0), COALESCE(n.uts,0), "
                    + "COALESCE(n.uas,0), COALESCE(n.nilai_akhir,0), COALESCE(n.huruf,'-') "
                    + "FROM tb_krs k JOIN tb_krs_detail kd ON kd.id_krs=k.id_krs JOIN tb_mahasiswa m ON m.nim=k.nim "
                    + "LEFT JOIN tb_nilai n ON n.nim=m.nim AND n.kode_mk=kd.kode_mk AND n.periode=k.periode "
                    + "WHERE kd.kode_mk=? AND k.status='DISETUJUI' AND k.periode=? ORDER BY m.nim", kode, Util.PERIODE);
            for (int i = 0; i < dasar.getRowCount(); i++) {
                Object[] b = new Object[7];
                for (int j = 0; j < 7; j++) b[j] = dasar.getValueAt(i, j);
                m.addRow(b);
            }
            tabel.setModel(m);
            if (m.getRowCount() == 0) Util.info(this, "Belum ada mahasiswa dengan KRS disetujui untuk mata kuliah ini");
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void simpan() {
        if (tabel.getRowCount() == 0) {
            Util.peringatan(this, "Muat daftar mahasiswa dulu");
            return;
        }
        if (tabel.isEditing()) tabel.getCellEditor().stopCellEditing();
        String kode = cmbMk.getSelectedItem().toString();
        double[] nilai = new double[3];
        try {
            for (int i = 0; i < tabel.getRowCount(); i++) {
                for (int j = 0; j < 3; j++) {
                    nilai[j] = Double.parseDouble(tabel.getValueAt(i, j + 2).toString().trim());
                    if (nilai[j] < 0 || nilai[j] > 100) throw new NumberFormatException();
                }
                double akhir = 0;
                for (int j = 0; j < 3; j++) akhir += nilai[j] * Util.PERSEN[j];
                String huruf = Util.huruf(akhir);
                Util.exec("INSERT INTO tb_nilai (nim,kode_mk,periode,tugas,uts,uas,nilai_akhir,huruf,bobot) "
                        + "VALUES (?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE tugas=VALUES(tugas), uts=VALUES(uts), "
                        + "uas=VALUES(uas), nilai_akhir=VALUES(nilai_akhir), huruf=VALUES(huruf), bobot=VALUES(bobot)",
                        tabel.getValueAt(i, 0).toString(), kode, Util.PERIODE, nilai[0], nilai[1], nilai[2],
                        akhir, huruf, Util.bobot(huruf));
            }
            Util.info(this, "Nilai tersimpan");
            muatMahasiswa();
        } catch (NumberFormatException ex) {
            Util.peringatan(this, "Nilai harus angka antara 0 sampai 100");
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class PanelKHS extends PanelDasar {
    private static final double[] BATAS_IPK = {3.5, 3.0, 2.5, 2.0, 0};
    private static final String[] PREDIKAT = {"Dengan Pujian", "Sangat Memuaskan", "Memuaskan", "Cukup", "Perlu Pembinaan"};
    private JLabel lblIps = new JLabel(" ");
    private JLabel lblEval = new JLabel(" ");
    private JTable tabel = new JTable();
    private JButton btnKhs = new JButton("Cetak KHS");
    private JButton btnTranskrip = new JButton("Cetak Transkrip");

    public PanelKHS() {
        setLayout(new BorderLayout());
        JPanel atas = new JPanel(new GridLayout(2, 1));
        JPanel baris1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        baris1.add(btnKhs);
        baris1.add(btnTranskrip);
        baris1.add(lblIps);
        atas.add(baris1);
        atas.add(lblEval);
        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        btnKhs.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { cetak(false); }
        });
        btnTranskrip.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { cetak(true); }
        });
    }

    private String predikat(double ipk) {
        for (int i = 0; i < BATAS_IPK.length; i++) {
            if (ipk >= BATAS_IPK[i]) return PREDIKAT[i];
        }
        return PREDIKAT[PREDIKAT.length - 1];
    }

    private double hitung(String periode) throws SQLException {
        String sql = "SELECT SUM(n.bobot*mk.sks)/SUM(mk.sks) FROM tb_nilai n JOIN tb_matakuliah mk ON mk.kode_mk=n.kode_mk WHERE n.nim=?";
        String hasil = (periode == null) ? Util.scalar(sql, Session.id) : Util.scalar(sql + " AND n.periode=?", Session.id, periode);
        return hasil == null ? -1 : Double.parseDouble(hasil);
    }

    public void muat() {
        isiTabel(tabel, "SELECT mk.kode_mk AS Kode, mk.nama_mk AS `Mata Kuliah`, mk.sks AS SKS, n.tugas AS Tugas, "
                + "n.uts AS UTS, n.uas AS UAS, n.nilai_akhir AS `Nilai Akhir`, n.huruf AS Huruf, n.bobot AS Bobot "
                + "FROM tb_nilai n JOIN tb_matakuliah mk ON mk.kode_mk=n.kode_mk WHERE n.nim=? AND n.periode=? "
                + "ORDER BY mk.kode_mk", Session.id, Util.PERIODE);
        try {
            double ips = hitung(Util.PERIODE);
            double ipk = hitung(null);
            if (ips < 0) {
                lblIps.setText("  Nilai periode " + Util.PERIODE + " belum diinput dosen");
                lblEval.setText(" ");
            } else {
                lblIps.setText("  IPS: " + Util.desimal(ips) + "     IPK: " + Util.desimal(ipk));
                lblEval.setText("  Evaluasi hasil belajar: " + predikat(ipk)
                        + (ipk < 2.0 ? " (disarankan konsultasi dengan dosen wali dan mengulang mata kuliah)" : ""));
            }
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }

    private void cetak(boolean semuaPeriode) {
        try {
            String sql = "SELECT n.periode, mk.kode_mk, mk.nama_mk, mk.sks, n.nilai_akhir, n.huruf FROM tb_nilai n "
                    + "JOIN tb_matakuliah mk ON mk.kode_mk=n.kode_mk WHERE n.nim=? "
                    + (semuaPeriode ? "" : "AND n.periode=? ") + "ORDER BY n.periode, mk.kode_mk";
            DefaultTableModel m = semuaPeriode ? Util.tabel(sql, Session.id) : Util.tabel(sql, Session.id, Util.PERIODE);
            if (m.getRowCount() == 0) {
                Util.info(this, "Belum ada nilai yang bisa dicetak");
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append("=====================================================\n");
            sb.append(semuaPeriode ? "                  TRANSKRIP NILAI\n" : "             KARTU HASIL STUDI (KHS)\n");
            sb.append("=====================================================\n");
            sb.append("NIM   : ").append(Session.id).append("\n");
            sb.append("Nama  : ").append(Session.nama).append("\n");
            if (!semuaPeriode) sb.append("Periode: ").append(Util.PERIODE).append("\n");
            sb.append("-----------------------------------------------------\n");
            sb.append(String.format("%-12s %-8s %-24s %-4s %-6s %s\n", "Periode", "Kode", "Mata Kuliah", "SKS", "Nilai", "Huruf"));
            for (int i = 0; i < m.getRowCount(); i++) {
                sb.append(String.format("%-12s %-8s %-24s %-4s %-6s %s\n", m.getValueAt(i, 0), m.getValueAt(i, 1),
                        m.getValueAt(i, 2), m.getValueAt(i, 3), Util.desimal(((Number) m.getValueAt(i, 4)).doubleValue()),
                        m.getValueAt(i, 5)));
            }
            sb.append("-----------------------------------------------------\n");
            if (!semuaPeriode) sb.append("IPS : ").append(Util.desimal(hitung(Util.PERIODE))).append("\n");
            double ipk = hitung(null);
            sb.append("IPK : ").append(Util.desimal(ipk)).append("\n");
            sb.append("Predikat: ").append(predikat(ipk)).append("\n");
            Util.tampilCetak(this, semuaPeriode ? "Cetak Transkrip" : "Cetak KHS", sb.toString(),
                    (semuaPeriode ? "Transkrip_" : "KHS_") + Session.id + ".txt");
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}

class PanelLaporan extends PanelDasar {
    private static final String[] JENIS = {"Pembayaran Bulanan", "KRS Bulanan", "Absensi Bulanan"};
    private JComboBox<String> cmbJenis = new JComboBox<String>(JENIS);
    private JComboBox<String> cmbBulan = new JComboBox<String>(Util.BULAN);
    private JSpinner spnTahun;
    private JButton btnTampil = new JButton("Tampilkan");
    private JLabel lblTotal = new JLabel(" ");
    private JTable tabel = new JTable();

    public PanelLaporan() {
        setLayout(new BorderLayout());
        Calendar kal = Calendar.getInstance();
        cmbBulan.setSelectedIndex(kal.get(Calendar.MONTH));
        spnTahun = new JSpinner(new SpinnerNumberModel(kal.get(Calendar.YEAR), 2000, 2100, 1));
        spnTahun.setEditor(new JSpinner.NumberEditor(spnTahun, "#"));

        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        atas.add(new JLabel("Jenis laporan:"));
        atas.add(cmbJenis);
        atas.add(new JLabel("Bulan:"));
        atas.add(cmbBulan);
        atas.add(new JLabel("Tahun:"));
        atas.add(spnTahun);
        atas.add(btnTampil);
        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bawah.add(lblTotal);
        add(bawah, BorderLayout.SOUTH);

        btnTampil.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { tampilkan(); }
        });
    }

    public void muat() { tampilkan(); }

    private void tampilkan() {
        int bulan = cmbBulan.getSelectedIndex() + 1;
        int tahun = ((Number) spnTahun.getValue()).intValue();
        String periodeTeks = Util.BULAN[bulan - 1] + " " + tahun;
        try {
            DefaultTableModel m;
            switch (cmbJenis.getSelectedIndex()) {
                case 0:
                    m = Util.tabel("SELECT p.id_bayar AS ID, p.nim AS NIM, m.nama AS Nama, p.jenis AS Jenis, "
                            + "p.jumlah AS Jumlah, p.tgl_bayar AS Tanggal FROM tb_pembayaran p "
                            + "JOIN tb_mahasiswa m ON m.nim=p.nim WHERE MONTH(p.tgl_bayar)=? AND YEAR(p.tgl_bayar)=? "
                            + "ORDER BY p.tgl_bayar", bulan, tahun);
                    long total = 0;
                    for (int i = 0; i < m.getRowCount(); i++) total += ((Number) m.getValueAt(i, 4)).longValue();
                    lblTotal.setText("Laporan pembayaran " + periodeTeks + ": " + m.getRowCount()
                            + " transaksi, total pemasukan " + Util.rupiah(total));
                    break;
                case 1:
                    m = Util.tabel("SELECT k.id_krs AS ID, k.nim AS NIM, m.nama AS Nama, k.periode AS Periode, "
                            + "k.tgl_isi AS Tanggal, k.status AS Status FROM tb_krs k "
                            + "JOIN tb_mahasiswa m ON m.nim=k.nim WHERE MONTH(k.tgl_isi)=? AND YEAR(k.tgl_isi)=? "
                            + "ORDER BY k.tgl_isi", bulan, tahun);
                    lblTotal.setText("Laporan KRS " + periodeTeks + ": " + m.getRowCount() + " pengajuan");
                    break;
                default:
                    m = Util.tabel("SELECT a.kode_mk AS Kode, mk.nama_mk AS `Mata Kuliah`, "
                            + "SUM(a.status='HADIR') AS Hadir, SUM(a.status='IZIN') AS Izin, "
                            + "SUM(a.status='SAKIT') AS Sakit, SUM(a.status='ALPA') AS Alpa "
                            + "FROM tb_absensi a JOIN tb_matakuliah mk ON mk.kode_mk=a.kode_mk "
                            + "WHERE MONTH(a.tanggal)=? AND YEAR(a.tanggal)=? GROUP BY a.kode_mk, mk.nama_mk "
                            + "ORDER BY a.kode_mk", bulan, tahun);
                    lblTotal.setText("Rekap absensi " + periodeTeks + ": " + m.getRowCount() + " mata kuliah");
            }
            tabel.setModel(m);
        } catch (SQLException ex) {
            Util.pesanError(this, ex);
        }
    }
}
