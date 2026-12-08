package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Controller untuk mengelola seluruh proses pengajuan dan pemantauan servis komputer
 * pelanggan melalui Firebase Realtime Database.
 *
 * Controller ini menangani penyimpanan permohonan servis, pembuatan nomor tiket,
 * pengambilan data servis, pemantauan perubahan status secara realtime,
 * pembaruan informasi pengerjaan, serta pengelolaan listener Firebase.
 *
 * Data servis disinkronkan dengan beberapa halaman aplikasi, yaitu
 * ServiceKomputerActivity, StatusActivity, dan TrackerActivity.
 */
class ServisController {


    companion object {
        private const val TAG = "ServisController"
        private const val NODE_SERVIS = "servis_komputer"
        private const val COUNTER_SERVIS = "servis_komputer"
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    /**
     * Model data yang merepresentasikan informasi pengajuan servis komputer pelanggan.
     *
     * Menyimpan identitas tiket, informasi pelanggan, detail perangkat,
     * keluhan kerusakan, metode layanan, alamat, status pengerjaan,
     * waktu pengajuan, riwayat aktivitas teknisi, dan hasil servis.
     *
     * @property idServis ID unik pengajuan servis yang digunakan sebagai key di Firebase.
     * @property idTiket Nomor tiket servis yang ditampilkan kepada pelanggan.
     * @property userId ID pengguna yang mengajukan permohonan servis.
     * @property namaPelanggan Nama lengkap pelanggan.
     * @property nomorHp Nomor telepon pelanggan.
     * @property jenisPerangkat Jenis perangkat yang diajukan untuk diperbaiki.
     * @property merekModel Merek dan model perangkat.
     * @property perangkat Informasi nama atau model perangkat.
     * @property keluhanKerusakan Deskripsi keluhan kerusakan perangkat.
     * @property kendala Keterangan kendala yang dialami pelanggan.
     * @property jenisLayanan Jenis layanan servis yang dipilih.
     * @property metode Metode penanganan atau pengiriman perangkat.
     * @property lokasiPenjemputan Lokasi penjemputan perangkat.
     * @property alamat Alamat pelanggan atau lokasi layanan.
     * @property catatanKurir Catatan tambahan untuk proses penjemputan.
     * @property statusServis Status utama pengerjaan servis.
     * @property status Status alternatif untuk kompatibilitas data status.
     * @property tanggalMasuk Waktu pengajuan servis dalam format timestamp.
     * @property tanggalDibuat Tanggal pengajuan servis dalam format teks.
     * @property waktuMulai Timestamp waktu mulai pengerjaan servis oleh teknisi.
     * @property tanggalMulai Teks tanggal dan waktu mulai pengerjaan servis.
     * @property waktuDitunda Timestamp waktu penundaan servis jika terjadi.
     * @property tanggalDitunda Teks tanggal dan waktu penundaan servis.
     * @property waktuSelesai Timestamp waktu penyelesaian servis.
     * @property tanggalSelesai Teks tanggal dan waktu penyelesaian servis.
     * @property alasanPenundaan Alasan penundaan servis dari teknisi.
     * @property hasilPemeriksaan Hasil pemeriksaan perangkat oleh teknisi.
     * @property catatanTeknisi Catatan tambahan dari teknisi.
     * @property deskripsiPekerjaan Deskripsi pekerjaan yang dilakukan teknisi.
     * @property penyebabKerusakan Penyebab kerusakan yang ditemukan teknisi.
     * @property tindakanPerbaikan Tindakan perbaikan yang dilakukan teknisi.
     * @property komponenDiganti Informasi komponen yang diganti saat perbaikan.
     * @property fotoHasilBase64 Foto hasil perbaikan dalam format Base64.
     * @property namaTeknisi Nama teknisi yang menangani pesanan servis.
     * @property hasilServis Keterangan ringkasan hasil pengerjaan atau perbaikan perangkat.
     */
    @IgnoreExtraProperties
    data class RiwayatAktivitasServis(
        var id: String = "",
        var status: String = "",
        var judul: String = "",
        var deskripsi: String = "",
        var catatan: String = "",
        var namaTeknisi: String = "",
        var timestamp: Long = 0L,
        var tanggalFormatted: String = ""
    )

    @IgnoreExtraProperties
    data class ServisKomputer(
        var idServis: String = "",
        var idTiket: String = "#TC-2024-0087",
        var userId: String = "",
        var namaPelanggan: String = "",
        var nomorHp: String = "",
        var jenisPerangkat: String = "",
        var merekModel: String = "",
        var perangkat: String = "",
        var keluhanKerusakan: String = "",
        var kendala: String = "",
        var jenisLayanan: String = "Penjemputan Teknisi",
        var metode: String = "Penjemputan Teknisi",
        var lokasiPenjemputan: String = "",
        var alamat: String = "",
        var catatanKurir: String = "",
        var statusServis: String = "",
        var status: String = "",
        var tanggalMasuk: Long = 0L,
        var tanggalDibuat: String = "13 Okt 2026, 09:30 WIB",
        var waktuMulai: Long = 0L,
        var tanggalMulai: String = "",
        var waktuDitunda: Long = 0L,
        var tanggalDitunda: String = "",
        var waktuSelesai: Long = 0L,
        var tanggalSelesai: String = "",
        var alasanPenundaan: String = "",
        var hasilPemeriksaan: String = "",
        var catatanTeknisi: String = "",
        var deskripsiPekerjaan: String = "",
        var penyebabKerusakan: String = "",
        var tindakanPerbaikan: String = "",
        var komponenDiganti: String = "",
        var fotoHasilBase64: String = "",
        var namaTeknisi: String = "",
        var hasilServis: String = "",
        var riwayatAktivitas: Map<String, RiwayatAktivitasServis> = emptyMap()
    ) {
        /**
         * Mengambil status servis yang akan ditampilkan pada antarmuka aplikasi.
         *
         * Mengutamakan nilai statusServis jika tersedia. Jika kosong, fungsi akan
         * menggunakan nilai status sebagai alternatif. Apabila keduanya kosong,
         * status default "Tiket Diterima" akan digunakan.
         *
         * @return Status servis yang dapat ditampilkan kepada pengguna.
         */
        fun getDisplayStatus(): String {
            return when {
                statusServis.isNotBlank() -> statusServis
                status.isNotBlank() -> status
                else -> "Tiket Diterima"
            }
        }

        /**
         * Memeriksa apakah tiket servis sudah menyelesaikan seluruh proses pengerjaan.
         *
         * Pemeriksaan dilakukan berdasarkan status yang diperoleh dari getDisplayStatus()
         * dengan mengabaikan perbedaan huruf besar dan kecil.
         *
         * Status yang dianggap selesai adalah "Selesai" dan "Completed".
         *
         * @return true jika servis sudah selesai, atau false jika masih dalam proses.
         */
        fun isSelesai(): Boolean {
            val s = getDisplayStatus().trim()
            return s.equals("Selesai", ignoreCase = true) || s.equals("Completed", ignoreCase = true)
        }
    }

    /**
     * Menyimpan permohonan servis baru menggunakan parameter sederhana
     * untuk mendukung kompatibilitas dengan pemanggilan fungsi versi sebelumnya.
     *
     * Informasi identitas pelanggan diambil dari SessionManager.
     * Model perangkat ditentukan berdasarkan merekModel, atau menggunakan
     * jenisPerangkat apabila merekModel kosong.
     *
     * Selanjutnya, data diteruskan ke insertServis() dengan parameter lengkap.
     *
     * @param jenisPerangkat Jenis perangkat yang ingin diperbaiki.
     * @param merekModel Merek dan model perangkat.
     * @param keluhan Deskripsi kerusakan atau kendala perangkat.
     * @param jenisLayanan Metode layanan servis yang dipilih pelanggan.
     * @param alamat Alamat atau lokasi layanan servis.
     * @param onSuccess Callback ketika permohonan berhasil disimpan.
     * @param onFailure Callback yang menerima exception jika penyimpanan gagal.
     */
    fun insertServis(
        jenisPerangkat: String,
        merekModel: String,
        keluhan: String,
        jenisLayanan: String,
        alamat: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val currentName = if (SessionManager.userName.isNotBlank()) SessionManager.userName else "Budi Santoso"
        val currentPhone = if (SessionManager.userPhone.isNotBlank()) SessionManager.userPhone else "0822000002"
        val modelPerangkat = if (merekModel.isNotBlank()) merekModel else jenisPerangkat

        insertServis(
            namaPelanggan = currentName,
            perangkat = modelPerangkat,
            kendala = keluhan,
            metode = jenisLayanan,
            alamat = alamat,
            nomorHp = currentPhone,
            catatan = "",
            onSuccess = { onSuccess() },
            onFailure = onFailure
        )
    }

    /**
     * Menyimpan permohonan servis baru dari form ServiceKomputerActivity
     * ke Firebase Realtime Database.
     *
     * Proses penyimpanan meliputi:
     * - Mengambil ID pengguna aktif dari SessionManager.
     * - Membuat nomor tiket secara otomatis dengan format TC-2024-xxxx.
     * - Mengambil timestamp dan membentuk tanggal pengajuan.
     * - Menyusun informasi pelanggan dan perangkat ke dalam objek ServisKomputer.
     * - Menetapkan status awal tiket menjadi "Tiket Diterima".
     * - Menyimpan data servis berdasarkan ID yang telah dibuat.
     *
     * @param namaPelanggan Nama lengkap pelanggan yang mengajukan servis.
     * @param perangkat Nama atau model perangkat yang ingin diperbaiki.
     * @param kendala Deskripsi kerusakan atau kendala perangkat.
     * @param metode Metode layanan servis yang dipilih pelanggan.
     * @param alamat Alamat atau lokasi layanan servis.
     * @param nomorHp Nomor telepon pelanggan.
     * @param catatan Catatan tambahan untuk proses servis.
     * @param onSuccess Callback yang menerima nomor tiket setelah berhasil disimpan.
     * @param onFailure Callback yang menerima exception jika proses gagal.
     */
    fun insertServis(
        namaPelanggan: String,
        perangkat: String,
        kendala: String,
        metode: String,
        alamat: String,
        nomorHp: String,
        catatan: String = "",
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_SERVIS,
            prefix = "TC-2024-",
            digits = 4,
            onSuccess = { idGen ->
                val idTiketFormatted = "#$idGen"
                val now = System.currentTimeMillis()
                val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm 'WIB'", Locale.forLanguageTag("id-ID"))
                val formattedDate = dateFormat.format(Date(now))

                val data = ServisKomputer(
                    idServis = idGen,
                    idTiket = idTiketFormatted,
                    userId = currentUserId,
                    namaPelanggan = namaPelanggan,
                    nomorHp = nomorHp,
                    jenisPerangkat = perangkat,
                    merekModel = perangkat,
                    perangkat = perangkat,
                    keluhanKerusakan = kendala,
                    kendala = kendala,
                    jenisLayanan = metode,
                    metode = metode,
                    lokasiPenjemputan = alamat,
                    alamat = alamat,
                    catatanKurir = catatan,
                    statusServis = "Tiket Diterima",
                    tanggalMasuk = now,
                    tanggalDibuat = formattedDate,
                    hasilServis = ""
                )

                database.getReference(NODE_SERVIS)
                    .child(idGen)
                    .setValue(data)
                    .addOnSuccessListener {
                        Log.d(TAG, "insert servis success id=$idGen tiket=$idTiketFormatted")
                        kirimNotifikasiServis(
                            userId = currentUserId,
                            judul = "Pengajuan Servis Diterima",
                            isi = "Permohonan servis ($idTiketFormatted) untuk $perangkat berhasil dibuat. Teknisi akan segera memprosesnya.",
                            kategori = "Servis"
                        )
                        kirimNotifikasiServis(
                            userId = "U003",
                            judul = "Pesanan Servis Baru",
                            isi = "Pelanggan $namaPelanggan mengajukan servis $perangkat ($idTiketFormatted). Kendala: $kendala.",
                            kategori = "Servis"
                        )
                        onSuccess(idTiketFormatted)
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "insert servis failed: ${e.message}")
                        onFailure(e)
                    }
            },
            onFailure = { error ->
                Log.e(TAG, "Gagal membuat ID servis: ${error.message}")
                onFailure(error)
            }
        )
    }

    // NOTE: Menyimpan objek permohonan servis langsung ke Firebase dengan validasi fallback otomatis
    fun insertServis(
        servis: ServisKomputer,
        onSuccess: (String) -> Unit = {},
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (servis.userId.isNotBlank()) servis.userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        if (servis.idServis.isNotBlank()) {
            val toSave = servis.copy(userId = currentUserId)
            database.getReference(NODE_SERVIS)
                .child(servis.idServis)
                .setValue(toSave)
                .addOnSuccessListener { onSuccess(toSave.idTiket) }
                .addOnFailureListener(onFailure)
            return
        }

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_SERVIS,
            prefix = "TC-2024-",
            digits = 4,
            onSuccess = { idGen ->
                val idTiketFormatted = if (servis.idTiket.startsWith("#TC-")) servis.idTiket else "#$idGen"
                val now = if (servis.tanggalMasuk > 0L) servis.tanggalMasuk else System.currentTimeMillis()

                val toSave = servis.copy(
                    idServis = idGen,
                    idTiket = idTiketFormatted,
                    userId = currentUserId,
                    tanggalMasuk = now
                )

                database.getReference(NODE_SERVIS)
                    .child(idGen)
                    .setValue(toSave)
                    .addOnSuccessListener { onSuccess(idTiketFormatted) }
                    .addOnFailureListener(onFailure)
            },
            onFailure = onFailure
        )
    }

    /**
     * Mengambil detail pengajuan servis berdasarkan nomor tiket pelanggan.
     *
     * Pencarian dilakukan dengan menghapus awalan "#" dari nomor tiket,
     * kemudian memeriksa data berdasarkan ID langsung maupun mencocokkan
     * idTiket dan idServis pada seluruh data servis di Firebase.
     *
     * @param tiketId Nomor tiket servis yang ingin dicari, misalnya "#TC-2024-0087".
     * @param onSuccess Callback yang menerima objek ServisKomputer jika ditemukan,
     * atau null jika data tidak tersedia.
     * @param onFailure Callback yang menerima exception jika pengambilan data gagal.
     */
    fun getServisByTiketId(
        tiketId: String,
        onSuccess: (ServisKomputer?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cleanId = tiketId.removePrefix("#")

        database.getReference(NODE_SERVIS)
            .get()
            .addOnSuccessListener { snapshot ->
                val directChild = snapshot.child(cleanId).getValue(ServisKomputer::class.java)
                val list = snapshot.children.mapNotNull { it.getValue(ServisKomputer::class.java) }
                val match = directChild ?: list.firstOrNull {
                    it.idTiket.equals(tiketId, ignoreCase = true) ||
                    it.idServis.equals(cleanId, ignoreCase = true) ||
                    it.idTiket.removePrefix("#").equals(cleanId, ignoreCase = true)
                }

                onSuccess(match)
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    /**
     * Mengambil tiket servis aktif milik pelanggan yang sedang login.
     *
     * Data servis diambil dari Firebase, kemudian diperiksa berdasarkan
     * ID pengguna dan status pengerjaan. Tiket pertama yang belum selesai
     * akan dikembalikan untuk ditampilkan pada StatusActivity.
     *
     * @param onSuccess Callback yang menerima tiket servis aktif,
     * atau null jika tidak ditemukan.
     * @param onFailure Callback yang menerima exception jika pengambilan data gagal.
     */
    fun getServisAktif(
        onSuccess: (ServisKomputer?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_SERVIS)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children.mapNotNull { it.getValue(ServisKomputer::class.java) }
                val userServis = if (list.any { it.userId.equals(currentUserId, ignoreCase = true) }) {
                    list.filter { it.userId.equals(currentUserId, ignoreCase = true) }
                } else {
                    list
                }
                val active = userServis.firstOrNull { !it.isSelesai() }
                onSuccess(active)
            }
            .addOnFailureListener(onFailure)
    }

    /**
     * Mengambil seluruh riwayat pengajuan servis komputer milik pelanggan
     * yang sedang login.
     *
     * Data difilter berdasarkan userId, kemudian diurutkan berdasarkan
     * tanggalMasuk dari pengajuan terbaru hingga terlama.
     *
     * @param onSuccess Callback yang menerima daftar riwayat servis pelanggan.
     * @param onFailure Callback yang menerima exception jika pengambilan data gagal.
     */
    fun getRiwayatServis(
        onSuccess: (List<ServisKomputer>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_SERVIS)
            .orderByChild("userId")
            .equalTo(currentUserId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(ServisKomputer::class.java) }
                    .sortedByDescending { it.tanggalMasuk }

                onSuccess(list)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "getRiwayatServis error: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Memantau perubahan detail tiket servis secara realtime berdasarkan nomor tiket.
     *
     * Menggunakan ValueEventListener untuk mendeteksi perubahan data pada Firebase.
     * Pencarian tiket dilakukan berdasarkan ID langsung, idTiket, atau idServis.
     *
     * Listener didaftarkan melalui ListenerManager agar dapat dikelola
     * dan dilepaskan ketika tidak lagi diperlukan.
     *
     * @param tiketId Nomor tiket servis yang ingin dipantau.
     * @param onUpdate Callback yang menerima data servis terbaru setiap terjadi perubahan.
     * @param onError Callback yang menerima exception jika listener mengalami kesalahan.
     */
    fun getServisByTiketIdRealtime(
        tiketId: String,
        onUpdate: (ServisKomputer?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val cleanId = tiketId.removePrefix("#")
        val key = "servis_detail_$cleanId"
        val ref = database.getReference(NODE_SERVIS)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val directChild = snapshot.child(cleanId).getValue(ServisKomputer::class.java)
                val list = snapshot.children.mapNotNull { it.getValue(ServisKomputer::class.java) }
                val match = directChild ?: list.firstOrNull {
                    it.idTiket.equals(tiketId, ignoreCase = true) ||
                    it.idServis.equals(cleanId, ignoreCase = true) ||
                    it.idTiket.removePrefix("#").equals(cleanId, ignoreCase = true)
                }

                onUpdate(match)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "getServisByTiketIdRealtime error: ${error.message}")
                onError(error.toException())
            }
        }
        listenerManager.registerListener(key, ref, listener)
    }

    /**
     * Memantau tiket servis aktif milik pelanggan secara realtime.
     *
     * Setiap perubahan data pada Firebase akan diperiksa untuk menemukan
     * tiket yang masih dalam proses pengerjaan. Jika tidak ditemukan tiket
     * milik pengguna saat ini, fungsi akan menggunakan seluruh data servis
     * sebagai alternatif pencarian.
     *
     * Listener didaftarkan menggunakan key berdasarkan ID pengguna
     * agar dapat dikelola secara terpisah.
     *
     * @param onUpdate Callback yang menerima tiket servis aktif terbaru,
     * atau null jika tidak ditemukan.
     * @param onError Callback yang menerima exception jika listener mengalami kesalahan.
     */
    fun getServisAktifRealtime(
        onUpdate: (ServisKomputer?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val key = "servis_aktif_$currentUserId"
        val ref = database.getReference(NODE_SERVIS)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(ServisKomputer::class.java) }
                // Ambil daftar tiket milik user saat ini, jika tidak ada filter userId yang cocok,
                // gunakan semua data yang ada di database agar pengujian perubahan di Firebase Console langsung tampil
                val userServis = if (list.any { it.userId.equals(currentUserId, ignoreCase = true) }) {
                    list.filter { it.userId.equals(currentUserId, ignoreCase = true) }
                } else {
                    list
                }

                // Cari tiket yang masih berjalan (belum berstatus Selesai)
                val active = userServis.firstOrNull { !it.isSelesai() }
                onUpdate(active)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "getServisAktifRealtime error: ${error.message}")
                onError(error.toException())
            }
        }
        listenerManager.registerListener(key, ref, listener)
    }

    /**
     * Memantau riwayat servis yang telah selesai secara realtime.
     *
     * Data servis diperiksa berdasarkan ID pengguna, kemudian difilter
     * untuk mengambil tiket dengan status selesai. Hasilnya diurutkan
     * berdasarkan tanggalMasuk dari yang terbaru hingga terlama.
     *
     * @param onUpdate Callback yang menerima daftar riwayat servis yang telah selesai.
     * @param onError Callback yang menerima exception jika listener mengalami kesalahan.
     */
    fun getRiwayatServisRealtime(
        onUpdate: (List<ServisKomputer>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val key = "servis_riwayat_$currentUserId"
        val ref = database.getReference(NODE_SERVIS)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(ServisKomputer::class.java) }
                val userServis = if (list.any { it.userId.equals(currentUserId, ignoreCase = true) }) {
                    list.filter { it.userId.equals(currentUserId, ignoreCase = true) }
                } else {
                    list
                }

                // Ambil semua tiket yang berstatus Selesai
                val riwayat = userServis
                    .filter { it.isSelesai() }
                    .sortedByDescending { it.tanggalMasuk }
                onUpdate(riwayat)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "getRiwayatServisRealtime error: ${error.message}")
                onError(error.toException())
            }
        }
        listenerManager.registerListener(key, ref, listener)
    }

    /**
     * Mengambil seluruh data pengajuan servis komputer dari semua pelanggan.
     *
     * Data diambil dari node servis_komputer Firebase Realtime Database,
     * kemudian diurutkan berdasarkan tanggalMasuk dari pengajuan terbaru
     * hingga terlama.
     *
     * Fungsi ini digunakan untuk menampilkan daftar pengajuan servis
     * pada halaman khusus teknisi atau admin.
     *
     * @param onSuccess Callback yang menerima seluruh daftar data servis.
     * @param onFailure Callback yang menerima exception jika pengambilan data gagal.
     */
    fun getSemuaServis(
        onSuccess: (List<ServisKomputer>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        database.getReference(NODE_SERVIS)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(ServisKomputer::class.java) }
                    .sortedByDescending { it.tanggalMasuk }

                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    /**
     * Memantau seluruh antrean pengajuan servis komputer secara realtime.
     *
     * Menggunakan ValueEventListener untuk mendeteksi penambahan,
     * perubahan, atau penghapusan data servis pada Firebase.
     *
     * Seluruh data diurutkan berdasarkan tanggalMasuk dari yang terbaru
     * hingga terlama sebelum diteruskan ke halaman teknisi.
     *
     * @param onUpdate Callback yang menerima daftar seluruh data servis terbaru.
     * @param onError Callback yang menerima exception jika listener mengalami kesalahan.
     */
    fun getSemuaServisRealtime(
        onUpdate: (List<ServisKomputer>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "all_servis"
        val ref = database.getReference(NODE_SERVIS)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { it.getValue(ServisKomputer::class.java) }
                    .sortedByDescending { it.tanggalMasuk }

                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    /**
     * Memperbarui status pengerjaan tiket servis berdasarkan ID servis.
     *
     * Awalan "#" pada ID akan dihapus sebelum proses pembaruan.
     * Jika ID tidak valid, callback kegagalan akan dipanggil.
     *
     * Pembaruan dilakukan pada field statusServis di Firebase Realtime Database.
     *
     * @param idServis ID servis yang statusnya ingin diperbarui.
     * @param statusBaru Status pengerjaan baru yang akan disimpan.
     * @param onSuccess Callback ketika pembaruan status berhasil.
     * @param onFailure Callback yang menerima exception jika pembaruan gagal.
     */
    fun updateStatusServis(
        idServis: String,
        statusBaru: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cleanId = idServis.removePrefix("#")

        if (cleanId.isBlank()) {
            onFailure(Exception("ID Servis tidak valid"))
            return
        }

        database.getReference(NODE_SERVIS)
            .child(cleanId)
            .get()
            .addOnSuccessListener { snapshot ->
                val servis = snapshot.getValue(ServisKomputer::class.java)
                val targetUser = servis?.userId ?: ""
                val perangkat = servis?.perangkat?.ifBlank { servis.merekModel } ?: "Perangkat"
                val tiket = servis?.idTiket ?: "#$cleanId"

                database.getReference(NODE_SERVIS)
                    .child(cleanId)
                    .child("statusServis")
                    .setValue(statusBaru)
                    .addOnSuccessListener {
                        if (targetUser.isNotBlank()) {
                            val judulNotif = if (statusBaru.equals("Selesai", ignoreCase = true)) "Servis Komputer Selesai ✅" else "Status Servis Diperbarui"
                            val isiNotif = if (statusBaru.equals("Selesai", ignoreCase = true)) {
                                "Pengerjaan servis $tiket untuk perangkat $perangkat telah selesai dikerjakan."
                            } else {
                                "Status pengerjaan servis $tiket ($perangkat) sekarang: $statusBaru."
                            }
                            kirimNotifikasiServis(targetUser, judulNotif, isiNotif, "Servis")
                        }
                        onSuccess()
                    }
                    .addOnFailureListener(onFailure)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Helper untuk mengirimkan notifikasi ke pelanggan atau teknisi pada modul servis komputer
    private fun kirimNotifikasiServis(
        userId: String,
        judul: String,
        isi: String,
        kategori: String = "Servis"
    ) {
        if (userId.isBlank()) return
        val notifikasiController = NotifikasiController()
        val notif = NotifikasiController.Notifikasi(
            userId = userId,
            judul = judul,
            isi = isi,
            kategori = kategori,
            timestamp = System.currentTimeMillis()
        )
        notifikasiController.insertNotifikasi(
            notifikasi = notif,
            onSuccess = {},
            onFailure = {}
        )
    }

    /**
     * Memperbarui hasil pengerjaan servis sekaligus mengubah status tiket
     * menjadi "Selesai".
     *
     * Kedua field diperbarui menggunakan updateChildren() agar perubahan
     * status dan hasil servis disimpan dalam satu operasi.
     *
     * @param idServis ID servis yang hasil pengerjaannya ingin diperbarui.
     * @param hasilServis Deskripsi hasil pemeriksaan atau perbaikan perangkat.
     * @param onSuccess Callback ketika pembaruan berhasil.
     * @param onFailure Callback yang menerima exception jika pembaruan gagal.
     */
    fun updateHasilServis(
        idServis: String,
        hasilServis: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cleanId = idServis.removePrefix("#")

        if (cleanId.isBlank()) {
            onFailure(Exception("ID Servis tidak valid"))
            return
        }

        val updates = mapOf(
            "statusServis" to "Selesai",
            "hasilServis" to hasilServis
        )

        database.getReference(NODE_SERVIS)
            .child(cleanId)
            .updateChildren(updates)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    /**
     * Menghapus listener realtime berdasarkan key yang telah didaftarkan.
     *
     * Digunakan untuk menghentikan pemantauan data Firebase tertentu
     * ketika halaman atau komponen yang menggunakannya tidak lagi aktif.
     *
     * @param key Key listener yang ingin dihapus dari ListenerManager.
     */
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    /**
     * Menghapus seluruh listener realtime yang sedang dikelola
     * oleh ListenerManager.
     *
     * Digunakan untuk menghentikan seluruh pemantauan data Firebase
     * ketika listener sudah tidak diperlukan.
     */
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }

    /**
     * Menginisialisasi data awal pengajuan servis komputer dan riwayat perbaikan
     * ke Firebase Realtime Database untuk keperluan pengujian aplikasi.
     *
     * Sebelum menyimpan data, fungsi memeriksa apakah node servis_komputer
     * sudah memiliki data. Jika sudah tersedia, proses seeder akan dibatalkan.
     *
     * Jika database masih kosong, fungsi akan:
     * - Membuat data contoh tiket servis aktif.
     * - Membuat data contoh riwayat servis yang telah selesai.
     * - Menyimpan seluruh data ke Firebase.
     * - Mengatur counter servis sesuai nomor tiket terakhir.
     *
     * @param onSuccess Callback ketika seluruh proses inisialisasi data berhasil.
     * @param onFailure Callback yang menerima pesan kesalahan jika proses seeder gagal.
     */
    fun seedServis(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ref = database.getReference(NODE_SERVIS)
        val counterRef = database.getReference("counters").child(COUNTER_SERVIS)

        ref.get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                onFailure("Seeder servis komputer sudah ada di database")
                return@addOnSuccessListener
            }

            val now = System.currentTimeMillis()
            val data = mapOf(
                "TC-2024-0087" to ServisKomputer(
                    idServis = "TC-2024-0087",
                    idTiket = "#TC-2024-0087",
                    userId = "U002",
                    namaPelanggan = "Budi Santoso",
                    nomorHp = "0822000002",
                    jenisPerangkat = "Laptop",
                    merekModel = "Laptop Asus ROG Strix G15",
                    perangkat = "Laptop Asus ROG Strix G15",
                    keluhanKerusakan = "Overheat & Penggantian Thermal Paste",
                    kendala = "Overheat & Penggantian Thermal Paste",
                    jenisLayanan = "Penjemputan Teknisi",
                    metode = "Penjemputan Teknisi",
                    lokasiPenjemputan = "Apartemen Sudirman Tower A Lt. 12 No. 1204, Jakarta Selatan",
                    alamat = "Apartemen Sudirman Tower A Lt. 12 No. 1204, Jakarta Selatan",
                    statusServis = "Sedang Diperbaiki",
                    tanggalMasuk = now - (2L * 86400000),
                    tanggalDibuat = "13 Okt 2026, 09:30 WIB",
                    hasilServis = ""
                ),
                "TC-2024-0062" to ServisKomputer(
                    idServis = "TC-2024-0062",
                    idTiket = "#TC-2024-0062",
                    userId = "U002",
                    namaPelanggan = "Budi Santoso",
                    nomorHp = "0822000002",
                    jenisPerangkat = "PC Desktop",
                    merekModel = "PC Gaming Core i7 RTX 3070",
                    perangkat = "PC Gaming Core i7 RTX 3070",
                    keluhanKerusakan = "Bersihkan Debu & Ganti PSU 650W",
                    kendala = "Bersihkan Debu & Ganti PSU 650W",
                    jenisLayanan = "Drop In (Antar ke Toko)",
                    metode = "Drop In (Antar ke Toko)",
                    lokasiPenjemputan = "Workshop Pemmob TechCare, Jl. Pemuda No. 12",
                    alamat = "Workshop Pemmob TechCare, Jl. Pemuda No. 12",
                    statusServis = "Selesai",
                    tanggalMasuk = now - (15L * 86400000),
                    tanggalDibuat = "28 Sep 2026, 10:00 WIB",
                    hasilServis = "Pembersihan debu selesai dan pergantian PSU 650W Bronze berhasil. Stresstest berjalan stabil tanpa crash."
                )
            )

            ref.updateChildren(data)
                .addOnSuccessListener {
                    counterRef.setValue(87L)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            onFailure(it.message ?: "Gagal mengatur counter servis")
                        }
                }
                .addOnFailureListener {
                    onFailure(it.message ?: "Gagal menyimpan seeder data servis")
                }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengakses Firebase database")
        }
    }

    // NOTE: Memantau seluruh pesanan servis komputer milik pelanggan tertentu secara realtime untuk StatusActivity
    fun getAllServisRealtimeByUser(
        userId: String = "",
        onUpdate: (List<ServisKomputer>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val key = "status_servis_$targetUserId"
        val ref = database.getReference(NODE_SERVIS)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { it.getValue(ServisKomputer::class.java) }
                    .filter { it.userId.equals(targetUserId, ignoreCase = true) }
                    .sortedByDescending { it.tanggalMasuk }
                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "getAllServisRealtimeByUser error: ${error.message}")
                onError(error.toException())
            }
        }
        listenerManager.registerListener(key, ref, listener)
    }

    // TODO: Tambahkan upload foto kerusakan perangkat via Firebase Storage untuk dokumentasi klaim garansi servis
}
