package com.example.pemmob

data class Question(
    val title: String,
    val subtitle: String,
    val options: List<String>
)

data class DiagnosisResult(
    val possibleCause: String,
    val probability: String,
    val solution1Title: String,
    val solution1Desc: String,
    val solution2Title: String,
    val solution2Desc: String,
    val solution3Title: String,
    val solution3Desc: String
)

object DiagnosisDataRepository {

    fun getQuestions(issueName: String): List<Question> {
        return when (issueName) {
            // 1. Komputer tidak menyala
            "Tidak bisa menyala" -> listOf(
                Question(
                    "Apakah lampu indikator daya (LED) menyala saat tombol power ditekan?",
                    "Periksa lampu LED di tombol power atau sisi samping bodi laptop/PC.",
                    listOf("Ya, Menyala", "Tidak Menyala Sama Sekali", "Menyala Sebentar Lalu Mati")
                ),
                Question(
                    "Apakah charger / kabel daya sudah terpasang kencang dan stopkontak berfungsi?",
                    "Coba uji colokan dengan alat elektronik lain untuk memastikan aliran listrik.",
                    listOf("Sudah Terpasang Kencang", "Belum Yakin / Belum Dicoba", "Kabel Terlihat Kendur")
                ),
                Question(
                    "Apakah terdengar suara kipas berputar atau getaran mesin saat tombol ditekan?",
                    "Dengarkan tanda kehidupan hardware di dalam unit komputer.",
                    listOf("Ada Suara Kipas / Mesin", "Hening Total Sama Sekali", "Ada Suara Beep Berulang")
                ),
                Question(
                    "Kapan masalah ini pertama kali terjadi?",
                    "Ketahui riwayat sebelum kejadian untuk mendeteksi lonjakan daya.",
                    listOf("Tiba-tiba Setelah Mati Lampu", "Setelah Terbentur / Ketumpahan Cairan", "Mati Normal Lalu Tidak Mau Nyala")
                )
            )

            // 2. Komputer lambat
            "Komputer lambat" -> listOf(
                Question(
                    "Sejak kapan komputer mulai terasa sangat lambat?",
                    "Identifikasi pemicu performa turun drastis.",
                    listOf("Baru Hari Ini / Tiba-tiba", "Sudah Beberapa Minggu Terakhir", "Sejak Update Windows / Software Baru")
                ),
                Question(
                    "Berapa perkiraan aplikasi yang berjalan bersamaan saat lemot terjadi?",
                    "Buka Task Manager jika memungkinkan untuk melihat beban memori RAM.",
                    listOf("Banyak (Browser Tab Banyak + Game/Editing)", "Sedikit (Hanya 1-2 Aplikasi Biasa)", "Lemot Bahkan Saat Baru Masuk Desktop")
                ),
                Question(
                    "Bagaimana kondisi sisa kapasitas penyimpanan di Drive C?",
                    "Sistem Windows memerlukan ruang bebas minimal 15% untuk virtual memory.",
                    listOf("Sangat Penuh (Warna Bar Merah)", "Masih Tersedia Lebih Dari 20GB", "Tidak Tahu / Belum Cek")
                ),
                Question(
                    "Apakah bodi laptop terasa panas berlebih saat melambat?",
                    "Panas berlebih memicu thermal throttling (penurunan kecepatan CPU).",
                    listOf("Ya, Bawah Laptop Sangat Panas", "Suhu Normal Biasa Saja", "Kipas Berdengung Keras")
                )
            )

            // 3. Cepat panas
            "Cepat panas" -> listOf(
                Question(
                    "Kapan suhu komputer mulai meningkat tajam?",
                    "Amati saat aktivitas apa panas ekstrem muncul.",
                    listOf("Saat Bermain Game / Rendering Berat", "Bahkan Saat Mengetik / Browsing Santai", "Baru 5 Menit Setelah Dinyalakan")
                ),
                Question(
                    "Apakah suara kipas pendingin terdengar berputar kencang atau justru hening?",
                    "Kipas berfungsi mengeluarkan hawa panas dari heatsink.",
                    listOf("Berputar Sangat Kencang dan Bising", "Hening Total (Kipas Diduga Mati)", "Kadang Berputar Kadang Macet")
                ),
                Question(
                    "Di mana biasanya Anda meletakkan komputer / laptop saat digunakan?",
                    "Permukaan empuk dapat menyumbat lubang intake pembuangan udara.",
                    listOf("Di Atas Meja Rata & Keras", "Di Atas Kasur / Sofa / Bantal", "Menggunakan Cooling Pad Tambahan")
                ),
                Question(
                    "Kapan terakhir kali laptop/PC dibersihkan dari debu atau diganti thermal paste?",
                    "Thermal paste umumnya mengering setelah 1-2 tahun pemakaian.",
                    listOf("Lebih Dari 1 Tahun Lalu / Belum Pernah", "Baru Saja 1-3 Bulan Lalu", "Tidak Tahu")
                )
            )

            // 4. Layar tidak tampil
            "Layar tidak tampil" -> listOf(
                Question(
                    "Apakah lampu indikator komputer menyala dan mesin beroperasi?",
                    "Pastikan apakah mesin hidup namun layar yang tidak menampilkan sinyal.",
                    listOf("Mesin & Lampu Nyala Normal", "Mesin Mati Total", "Lampu Berkedip Kuning/Oranye")
                ),
                Question(
                    "Apakah layar yang digunakan adalah layar bawaan laptop atau monitor eksternal?",
                    "Membedakan kendala kabel display eksternal atau modul panel internal.",
                    listOf("Layar Laptop Bawaan", "Monitor Eksternal (PC / Sambungan HDMI)", "Menggunakan Dua Layar Sekaligus")
                ),
                Question(
                    "Apakah kabel display (HDMI/VGA/DisplayPort) sudah dicek kekencangannya?",
                    "Untuk monitor eksternal, kabel kendor sering menjadi penyebab no signal.",
                    listOf("Sudah Dikencangkan dan Dicoba Ulang", "Belum Dicoba Cabut Pasang", "Tidak Menggunakan Kabel (Laptop)")
                ),
                Question(
                    "Jika disorot lampu senter HP ke layar, apakah terlihat bayangan teks samar?",
                    "Jika bayangan teks tampak, kemungkinan backlight inverter yang padam.",
                    listOf("Ya, Ada Bayangan Samar", "Benar-benar Gelap Gulita", "Layar Bergaris-garis / Pecah")
                )
            )

            // 5. Tidak ada suara
            "Tidak ada suara" -> listOf(
                Question(
                    "Apakah status volume di sudut kanan taskbar tidak dalam keadaan mute (silang merah)?",
                    "Periksa indikator audio slider pada sistem.",
                    listOf("Volume Aktif 100% Tidak Mute", "Ada Tanda Silang Merah (Mute)", "Ikon Audio Hilang dari Taskbar")
                ),
                Question(
                    "Perangkat audio apa yang saat ini ingin Anda gunakan?",
                    "Cek output device yang sedang terpilih sebagai default playback.",
                    listOf("Speaker Bawaan Laptop/PC", "Headphone / Headset Kabel 3.5mm", "Speaker Bluetooth Nirkabel")
                ),
                Question(
                    "Apakah suara hilang di semua aplikasi atau hanya di video/game tertentu?",
                    "Membedakan kerusakan driver global atau kesalahan setelan per aplikasi.",
                    listOf("Hilang Total di Semua Aplikasi & Youtube", "Hanya di Satu Aplikasi Tertentu", "Suara Terdengar Pecah / Kresek-kresek")
                ),
                Question(
                    "Apakah ada pesan 'No Audio Output Device Is Installed'?",
                    "Pesan ini menandakan driver sound card crash atau dinonaktifkan.",
                    listOf("Ya, Ada Pesan Tersebut", "Tidak Ada Pesan Error", "Tidak Yakin")
                )
            )

            // 6. Tidak bisa internet (PC)
            "Tidak bisa internet" -> listOf(
                Question(
                    "Apakah perangkat lain di rumah (misal smartphone) bisa mengakses internet?",
                    "Memastikan apakah kendala ada pada router atau kartu jaringan komputer Anda.",
                    listOf("Bisa, HP Normal Lancar", "Tidak, Semua Perangkat Ikut Terputus", "Belum Dicoba di Perangkat Lain")
                ),
                Question(
                    "Apakah adaptor WiFi atau LAN komputer terdeteksi aktif di Network Settings?",
                    "Periksa apakah mode Airplane aktif atau driver terdisable.",
                    listOf("Terdeteksi Aktif & Menyambung", "Adaptor WiFi Hilang / Disabling", "Ikon Globe Bumi dengan Tanda Silang")
                ),
                Question(
                    "Apakah nama SSID WiFi yang Anda sambungkan sudah benar?",
                    "Pastikan komputer tidak tersambung ke WiFi tetangga yang terkunci.",
                    listOf("Sudah Benar ke WiFi Rumah", "Belum Tersambung ke Jaringan Mana Pun", "Tersambung via Kabel LAN")
                ),
                Question(
                    "Apakah muncul pesan 'DNS Server Not Responding' saat buka web browser?",
                    "Kendala DNS sering diperbaiki dengan flush cache DNS atau restart DNS client.",
                    listOf("Ya, Muncul Error DNS", "Hanya Loading Berputar Terus", "Pesan 'No Internet Access'")
                )
            )

            // 7. Sering mati sendiri
            "Sering mati sendiri" -> listOf(
                Question(
                    "Kapan komputer biasanya tiba-tiba mati sendiri?",
                    "Perhatikan pola waktu terjadinya kejadian.",
                    listOf("Saat Bermain Game / Rendering Berat", "Secara Acak Kapan Saja", "Tepat Beberapa Menit Setelah Nyala")
                ),
                Question(
                    "Apakah bodi komputer terasa panas menyengat sesaat sebelum mati?",
                    "Thermal protection mematikan sistem darurat untuk mencegah CPU terbakar.",
                    listOf("Sangat Panas Menyengat", "Suhu Hangat Wajar", "Dingin Biasa")
                ),
                Question(
                    "Sebelum mati, apakah muncul layar biru (Blue Screen) atau langsung padam seketika?",
                    "Layar biru mengindikasikan driver/crash, padam seketika mengindikasikan daya/PSU.",
                    listOf("Langsung Padam Hening Seketika", "Muncul Blue Screen Kode QR", "Restart Otomatis Berulang-ulang")
                ),
                Question(
                    "Apakah masalah terjadi setelah penambahan periferal baru atau kabel colokan kendor?",
                    "Catu daya (PSU) yang overload tidak mampu menopang daya.",
                    listOf("Ya, Colokan Listrik Sering Goyang", "Tidak Ada Perangkat Baru", "Menggunakan Baterai Tanpa Charger")
                )
            )

            // 8. WiFi: Internet lambat
            "Internet lambat" -> listOf(
                Question(
                    "Apakah semua perangkat (HP, laptop, TV) mengalami kelambatan yang sama?",
                    "Membedakan gangguan massal jaringan ISP atau kendala spesifik perangkat.",
                    listOf("Ya, Semua Perangkat Lemot", "Hanya 1 Perangkat Tertentu", "Hanya Saat Akses Aplikasi Tertentu")
                ),
                Question(
                    "Berapa perkiraan jumlah perangkat yang sedang aktif tersambung saat ini?",
                    "Bandwidth paket WiFi terbagi rata ke seluruh gadget yang aktif streaming.",
                    listOf("1–3 Perangkat Saja", "4–7 Perangkat", "Lebih Dari 8 Perangkat (Termasuk CCTV & TV)")
                ),
                Question(
                    "Berapa jarak perangkat Anda dari router WiFi?",
                    "Semakin jauh jarak dan banyak tembok, kecepatan transfer data kian menurun.",
                    listOf("Dekat (Satu Ruangan Tanpa Sekat)", "Berbeda Ruangan (Terhalang 1-2 Tembok)", "Jauh di Lantai Berbeda")
                ),
                Question(
                    "Kapan kelambatan jaringan biasanya paling parah dirasakan?",
                    "Faktor jam sibuk (peak hours) lingkungan atau proses update otomatis.",
                    listOf("Malam Hari (Jam 19:00 - 22:00)", "Sepanjang Hari Terus-menerus", "Secara Acak Tidak Menentu")
                )
            )

            // 9. WiFi: Sinyal lemah
            "Sinyal lemah" -> listOf(
                Question(
                    "Berapa sisa bar sinyal WiFi yang tampil pada perangkat Anda?",
                    "Tangkapan sinyal menentukan kestabilan transmisi data.",
                    listOf("Hanya 1 Bar Saja", "2 Bar Naik Turun", "Sinyal Penuh Tapi Koneksi Tidak Stabil")
                ),
                Question(
                    "Berapa banyak sekat dinding atau lantai antara posisi Anda dan router?",
                    "Dinding beton tebal, kaca, dan cermin meredam frekuensi gelombang WiFi.",
                    listOf("Tanpa Sekat (Terlihat Langsung)", "Terhalang 1 Dinding Bata", "Terhalang 2+ Dinding Tebal atau Beda Lantai")
                ),
                Question(
                    "Apakah ada barang elektronik besar seperti microwave atau kulkas di dekat jalur sinyal?",
                    "Gelombang elektromagnetik dapat menginterferensi sinyal 2.4GHz.",
                    listOf("Ya, Ada Perangkat Elektronik Besar", "Tidak Ada, Jalur Terbuka", "Tidak Yakin")
                ),
                Question(
                    "Apakah ruangan lain di dekat router menerima sinyal penuh?",
                    "Memastikan bahwa antena router berfungsi normal memancarkan daya.",
                    listOf("Ya, Dekat Router Sinyal Penuh", "Di Dekat Router Pun Sinyal Lemah", "Belum Dicoba")
                )
            )

            // 10. WiFi: Tidak bisa terhubung
            "Tidak bisa terhubung" -> listOf(
                Question(
                    "Apakah nama jaringan WiFi (SSID) rumah Anda masih terlihat di daftar pencarian?",
                    "Memastikan radio pemancar router tidak dalam keadaan padam atau hidden.",
                    listOf("Nama WiFi Terlihat Jelas", "Nama WiFi Hilang dari Daftar", "Nama WiFi Muncul Lalu Hilang")
                ),
                Question(
                    "Apakah muncul pesan kesalahan saat mencoba menyambungkan?",
                    "Ketahui kode respon autentikasi dari router.",
                    listOf("Pesan 'Kata Sandi Salah' / Incorrect Password", "Pesan 'Tidak Dapat Terhubung ke Jaringan Ini'", "Hanya Menghubungkan... Lalu Batal")
                ),
                Question(
                    "Apakah ada perangkat lain di rumah yang saat ini sukses terhubung?",
                    "Memastikan kapasitas DHCP IP pool router belum habis.",
                    listOf("Perangkat Lain Lancar Terhubung", "Semua Perangkat Gagal Masuk", "Belum Dicek")
                ),
                Question(
                    "Apakah baru-baru ini ada perubahan kata sandi atau reset tombol router?",
                    "Perubahan enkripsi memerlukan opsi 'Forget Network' sebelum sambung ulang.",
                    listOf("Ya, Baru Ganti Password", "Tidak Ada Perubahan Sama Sekali", "Router Sempat Ditekan Tombol Reset")
                )
            )

            // 11. WiFi: Sering terputus
            "Sering terputus" -> listOf(
                Question(
                    "Apakah semua perangkat terputus bersamaan atau hanya perangkat Anda?",
                    "Membedakan router yang restart otomatis atau interferensi lokal.",
                    listOf("Semua Perangkat Ikut Terputus", "Hanya Perangkat Saya", "Kadang Bergantian")
                ),
                Question(
                    "Saat koneksi terputus, apakah lampu router mati lalu menyala kembali (restart)?",
                    "Router yang restart otomatis menandakan adaptor panas atau lonjakan listrik.",
                    listOf("Ya, Lampu Router Reboot Mati Hidup", "Lampu Router Tetap Menyala Tenang", "Tidak Terlihat Posisi Routernya")
                ),
                Question(
                    "Berapa frekuensi kejadian terputus dalam sehari?",
                    "Frekuensi membantu teknisi mengukur keausan komponen.",
                    listOf("Setiap 10-15 Menit Sekali", "Beberapa Kali Sehari", "Hanya Saat Hujan Deras")
                ),
                Question(
                    "Apakah koneksi kembali normal setelah menonaktifkan lalu mengaktifkan WiFi perangkat?",
                    "Jika ya, seringkali akibat lease time IP DHCP yang hang pada perangkat.",
                    listOf("Ya, Langsung Nyambung Lagi", "Tidak, Harus Menunggu Lama / Restart Router", "Kadang Berhasil Kadang Tidak")
                )
            )

            // 12. WiFi: Terhubung tanpa internet
            "Terhubung tanpa internet" -> listOf(
                Question(
                    "Apakah perangkat menampilkan status 'No Internet Access' / Tanda Seru Kuning?",
                    "Perangkat sukses mendapat IP lokal router namun tidak ada akses gateway luar.",
                    listOf("Ya, Status No Internet Access", "Hanya Tanda Seru Kuning", "Ikon Normal Tapi Browser Tidak Bisa Buka")
                ),
                Question(
                    "Bagaimana kondisi lampu indikator PON dan Internet pada modem/router?",
                    "Lampu PON/Internet menunjukkan status link fiber optik ke server pusat.",
                    listOf("Lampu Internet Hijau Menyala", "Lampu LOS Berkedip Merah", "Lampu Internet Padam Sama Sekali")
                ),
                Question(
                    "Apakah semua perangkat lain di rumah juga mengalami hal serupa?",
                    "Memastikan apakah kendala pemeliharaan jaringan pusat sedang terjadi.",
                    listOf("Ya, Semua Perangkat Sama", "Hanya Perangkat Saya", "Belum Dicoba di HP Lain")
                ),
                Question(
                    "Kapan terakhir kali router di-restart (cabut pasang colokan adaptor)?",
                    "Penyegaran routing IP session gateway.",
                    listOf("Belum Pernah Di-restart Hari Ini", "Sudah Di-restart Tadi Tapi Tetap Sama", "Baru Saja")
                )
            )

            // 13. WiFi: Lampu router bermasalah
            "Lampu router bermasalah" -> listOf(
                Question(
                    "Lampu indikator mana yang terlihat berbeda dari biasanya?",
                    "Setiap indikator mewakili fungsi perangkat (Power, PON, LOS, LAN, WLAN).",
                    listOf("Lampu bertuliskan 'LOS'", "Lampu bertuliskan 'Internet / PON'", "Lampu 'Power' Mati / Berkedip Merah")
                ),
                Question(
                    "Apa warna dan pola lampu indikator yang bermasalah tersebut?",
                    "Warna dan kedipan lampu memiliki arti khusus sesuai standar modem.",
                    listOf("Warna Merah Berkedip Cepat", "Warna Merah Menyala Terus", "Padam Total Tidak Ada Lampu Sama Sekali")
                ),
                Question(
                    "Apakah kabel kuning kecil (kabel optik dropcore) di bawah modem tertekuk tajam?",
                    "Serat kaca optik sangat sensitif terhadap tekukan patah atau kotoran debu.",
                    listOf("Kabel Tertekuk / Tertindih Benda", "Kabel Tampak Lurus & Aman", "Kabel Sempat Tersenggol Lepas")
                ),
                Question(
                    "Apakah router terasa sangat panas atau mengeluarkan bau janggal?",
                    "Peringatan keselamatan perangkat keras.",
                    listOf("Panas Wajar, Tidak Ada Bau", "Terasa Sangat Panas Ekstrem", "Tidak Ada Panas")
                )
            )

            // 14. WiFi: Ping tinggi / Lag game
            "Ping tinggi / Lag game" -> listOf(
                Question(
                    "Berapa perkiraan nilai ping saat ini saat bermain game atau streaming?",
                    "Periksa dengan test ping atau indikator lag di dalam game.",
                    listOf("Di Atas 200ms (Lag Parah)", "100–200ms (Sering Lag)", "50–100ms (Kadang Tersendat)")
                ),
                Question(
                    "Apakah lag terjadi hanya di game online atau juga saat video call/streaming?",
                    "Membedakan latency aplikasi atau gangguan umum jaringan.",
                    listOf("Hanya di Game Online", "Juga di Video Call & Streaming", "Semua Aktivitas Internet Terasa Berat")
                ),
                Question(
                    "Apakah Anda terhubung ke router via WiFi atau kabel LAN langsung?",
                    "Koneksi kabel LAN umumnya memberikan latency 5-10x lebih stabil dari WiFi.",
                    listOf("WiFi (Nirkabel)", "Kabel LAN (Ethernet)", "Tethering / Hotspot HP")
                ),
                Question(
                    "Pada jam berapa lag paling sering terjadi?",
                    "Jam sibuk malam dapat meningkatkan congestion pada jaringan ISP secara massal.",
                    listOf("Malam Hari (Jam 19:00-23:00)", "Sepanjang Hari, Tidak Menentu", "Hanya Saat Banyak Download Aktif")
                )
            )

            // 15. Masalah lainnya (Komputer / WiFi)
            "Masalah lainnya" -> listOf(
                Question(
                    "Jelaskan seberapa berat gangguan yang Anda rasakan saat ini?",
                    "Tingkat keparahan membantu prioritas penanganan teknisi.",
                    listOf("Sangat Mengganggu, Tidak Bisa Kerja", "Cukup Mengganggu Kadang Normal", "Sedikit Mengganggu Masih Bisa Dipakai")
                ),
                Question(
                    "Kapan pertama kali kendala ini mulai dirasakan?",
                    "Riwayat awal mula sangat membantu diagnosis jarak jauh.",
                    listOf("Baru Hari Ini", "Beberapa Hari Terakhir", "Sudah Lebih Dari Seminggu")
                ),
                Question(
                    "Apakah ada perubahan yang terjadi sebelum kendala ini muncul?",
                    "Perubahan konfigurasi, update, atau gangguan fisik dapat memicu masalah baru.",
                    listOf("Ada Update Software / Pengaturan", "Ada Gangguan Listrik / Petir", "Tidak Ada Perubahan Berarti")
                ),
                Question(
                    "Apakah restart perangkat sudah pernah dicoba?",
                    "Restart sering menjadi solusi dasar yang efektif untuk banyak kendala ringan.",
                    listOf("Sudah Dicoba, Masalah Berlanjut", "Sudah dan Sempat Membaik", "Belum Dicoba")
                )
            )

            // Default
            else -> listOf(
                Question(
                    "Kapan kendala ini pertama kali mulai dirasakan?",
                    "Amati kronologi awal munculnya masalah.",
                    listOf("Hari Ini", "Beberapa Hari Lalu", "Sudah Lama Berlangsung")
                ),
                Question(
                    "Apakah ada kejadian khusus sebelum kendala terjadi (mati lampu, update, terbentur)?",
                    "Faktor pemicu luar sangat membantu isolasi masalah.",
                    listOf("Mati Lampu / Lonjakan Listrik", "Update Sistem / Perubahan Pengaturan", "Tidak Ada Kejadian Khusus")
                ),
                Question(
                    "Apakah Anda sudah mencoba mematikan dan menyalakan kembali perangkat?",
                    "Langkah restart awal sederhana.",
                    listOf("Sudah Dicoba, Masih Bermasalah", "Belum Dicoba", "Tidak Bisa Dimatikan Normal")
                ),
                Question(
                    "Apakah kendala terjadi terus-menerus atau kadang muncul kadang hilang?",
                    "Karakteristik masalah intermiten vs permanen.",
                    listOf("Terus-menerus Setiap Saat", "Kadang Muncul Kadang Hilang", "Hanya di Waktu Tertentu")
                )
            )
        }
    }

    fun getDiagnosisResult(issueName: String): DiagnosisResult {
        return when (issueName) {
            "Tidak bisa menyala" -> DiagnosisResult(
                possibleCause = "Kemungkinan pasokan daya terhambat oleh adaptor charger rusak, baterai drop, atau gangguan kelistrikan internal motherboard.",
                probability = "Tinggi",
                solution1Title = "Periksa Sambungan Adaptor & Colokan",
                solution1Desc = "Pastikan kabel daya menancap sempurna di unit dan stopkontak. Coba pindahkan ke stopkontak lain yang terbukti menyala.",
                solution2Title = "Lakukan Power Reset Sederhana",
                solution2Desc = "Cabut charger (dan baterai jika tipe lepasan), tahan tombol power selama 30 detik tanpa daya. Colokkan kembali charger dan tekan power.",
                solution3Title = "Perhatikan Tanda Bahaya",
                solution3Desc = "Jika terdapat bau hangus atau panas abnormal pada adaptor, segera cabut dan jangan dipaksakan. Hubungi teknisi untuk pengecekan multimeter."
            )

            "Komputer lambat" -> DiagnosisResult(
                possibleCause = "Kemungkinan memori RAM atau media penyimpanan (HDD/SSD) bekerja pada kapasitas 100% akibat software latar belakang atau penumpukan file cache.",
                probability = "Tinggi",
                solution1Title = "Tutup Aplikasi Startup di Task Manager",
                solution1Desc = "Tekan Ctrl+Shift+Esc, buka tab Startup, lalu disable aplikasi berat yang tidak diperlukan saat komputer pertama kali menyala.",
                solution2Title = "Bersihkan Penyimpanan Drive C",
                solution2Desc = "Hapus file sementara menggunakan fitur bawaan 'Disk Cleanup' atau Storage Sense. Pastikan ada ruang kosong minimal 20GB.",
                solution3Title = "Lakukan Scan Keamanan",
                solution3Desc = "Jalankan Quick Scan menggunakan Windows Security untuk memastikan sistem bebas dari malware atau adware pemakan resource."
            )

            "Cepat panas" -> DiagnosisResult(
                possibleCause = "Kemungkinan saluran pembuangan udara terhalang debu tebal atau pasta termal pendingin CPU sudah kering/menurun daya hantarnya.",
                probability = "Tinggi",
                solution1Title = "Pindahkan ke Permukaan Keras & Rata",
                solution1Desc = "Gunakan laptop di atas meja datar. Jangan pernah meletakkan laptop di atas kasur, selimut, atau paha karena menutup lubang sirkulasi udara.",
                solution2Title = "Gunakan Stand / Cooling Pad",
                solution2Desc = "Beri jarak sedikit di bagian bawah laptop agar kipas leluasa menyedot udara segar dari luar.",
                solution3Title = "Hindari Membongkar Sendiri",
                solution3Desc = "Jika kipas berbunyi kasar atau suhu menembus 85°C, hindari membongkar heatsink sendiri agar komponen tidak korsleting. Ajukan servis pembersihan teknisi."
            )

            "Layar tidak tampil" -> DiagnosisResult(
                possibleCause = "Kemungkinan transmisi sinyal display terganggu, kabel monitor longgar, atau modul RAM/GPU memerlukan reseat pembersihan.",
                probability = "Sedang",
                solution1Title = "Pastikan Komputer Menyala Normal",
                solution1Desc = "Periksa apakah tombol CapsLock merespons lampu saat ditekan. Jika lampu CapsLock merespons, mesin hidup normal dan kendala murni pada tampilan.",
                solution2Title = "Cek & Kencangkan Kabel Display",
                solution2Desc = "Bagi pengguna monitor PC, cabut dan pasang ulang kabel HDMI/DisplayPort di kedua ujung. Pastikan monitor dalam mode input source yang benar.",
                solution3Title = "Gunakan Shortcut Restart Driver Grafis",
                solution3Desc = "Tekan kombinasi tombol Windows + Ctrl + Shift + B secara bersamaan untuk menyegarkan driver video Windows."
            )

            "Tidak ada suara" -> DiagnosisResult(
                possibleCause = "Kemungkinan output audio default terpilih salah, volume dalam mode mute per-aplikasi, atau driver audio mengalami crash.",
                probability = "Tinggi",
                solution1Title = "Periksa Pemilihan Output Perangkat",
                solution1Desc = "Klik ikon speaker di sudut kanan taskbar, klik tanda panah di samping slider volume, lalu pastikan memilih 'Speakers (Realtek/Audio)' yang benar.",
                solution2Title = "Jalankan Windows Audio Troubleshooter",
                solution2Desc = "Klik kanan ikon speaker di taskbar, pilih 'Troubleshoot sound problems' untuk membiarkan Windows mendeteksi dan reset service audio otomatis.",
                solution3Title = "Restart Perangkat",
                solution3Desc = "Restart komputer untuk memuat ulang driver audio yang mungkin macet setelah bangun dari mode Sleep."
            )

            "Tidak bisa internet" -> DiagnosisResult(
                possibleCause = "Kemungkinan cache DNS lokal komputer korup, adaptor jaringan hang, atau konfigurasi IP statis bentrok.",
                probability = "Tinggi",
                solution1Title = "Matikan & Aktifkan Kembali Adaptor WiFi",
                solution1Desc = "Matikan tombol WiFi di laptop selama 10 detik, lalu hidupkan kembali dan sambungkan ke jaringan rumah Anda.",
                solution2Title = "Lakukan Flush DNS via Command Prompt",
                solution2Desc = "Buka CMD sebagai admin, ketik 'ipconfig /flushdns' lalu tekan Enter. Ini akan membersihkan cache alamat web yang macet.",
                solution3Title = "Gunakan Fitur 'Forget Network'",
                solution3Desc = "Buka Pengaturan WiFi > Kelola Jaringan yang Dikenal > pilih WiFi Anda dan klik 'Lupakan/Forget', lalu masukkan kembali kata sandi."
            )

            "Sering mati sendiri" -> DiagnosisResult(
                possibleCause = "Kemungkinan mekanisme perlindungan termal (Thermal Shutdown) mematikan daya darurat atau adaptor catu daya (PSU) kekurangan daya stabil.",
                probability = "Tinggi",
                solution1Title = "Pastikan Ventilasi Udara Bebas Hambatan",
                solution1Desc = "Jauhkan bagian belakang casing atau bawah laptop dari dinding minimal 15 cm agar pembuangan panas optimal.",
                solution2Title = "Lepaskan Perangkat Eksternal yang Tidak Perlu",
                solution2Desc = "Cabut flashdisk, harddisk eksternal, atau lampu hias USB yang mungkin menyedot daya berlebih dan memicu proteksi arus pendek.",
                solution3Title = "Waspada Gejala Listrik Berbahaya",
                solution3Desc = "Jika komputer mati diiringi bau sangit atau percikan di stopkontak, cabut kabel utama segera dan jangan dinyalakan sebelum diperiksa teknisi."
            )

            "Internet lambat" -> DiagnosisResult(
                possibleCause = "Kemungkinan kapasitas bandwidth terbagi oleh aktivitas unduhan di perangkat lain, interferensi jarak frekuensi, atau router memerlukan penyegaran sesi.",
                probability = "Tinggi",
                solution1Title = "Kurangi Perangkat Terhubung Sementara",
                solution1Desc = "Putuskan sambungan WiFi sementara pada Smart TV, tablet, atau konsol game yang sedang tidak dipakai aktif.",
                solution2Title = "Dekatkan Perangkat ke Router",
                solution2Desc = "Hindari sekat dinding beton tebal untuk memaksimalkan tangkapan sinyal frekuensi 5GHz yang lebih kencang.",
                solution3Title = "Lakukan Restart Router (Power Cycle Aman)",
                solution3Desc = "Cabut adaptor router selama 30 detik, colokkan kembali. Tunggu hingga lampu indikator PON/Internet menyala hijau stabil."
            )

            "Sinyal lemah" -> DiagnosisResult(
                possibleCause = "Kemungkinan posisi penempatan router terhalang material peredam gelombang (dinding bata tebal, cermin, aquarium) atau jarak melebihi jangkauan efektif.",
                probability = "Tinggi",
                solution1Title = "Ubah Posisi Antena Router",
                solution1Desc = "Atur posisi antena router membentuk sudut 90 derajat (satu vertikal dan satu horizontal) agar pancaran gelombang menyebar merata.",
                solution2Title = "Jauhkan dari Benda Elektronik Pengganggu",
                solution2Desc = "Pastikan router tidak diletakkan tepat di samping kulkas, microwave, atau cordless phone yang memancarkan frekuensi serupa.",
                solution3Title = "Gunakan Frekuensi 2.4 GHz Jika Berada Jauh",
                solution3Desc = "Frekuensi 2.4GHz memiliki daya tembus dinding yang jauh lebih baik dibanding frekuensi 5GHz meskipun kecepatannya lebih rendah."
            )

            "Tidak bisa terhubung" -> DiagnosisResult(
                possibleCause = "Kemungkinan profil kata sandi di perangkat tidak sesuai dengan pengaturan router atau alokasi IP lokal (DHCP) pada router sedang penuh.",
                probability = "Tinggi",
                solution1Title = "Lupakan Jaringan (Forget Network)",
                solution1Desc = "Pilih nama WiFi Anda di pengaturan HP/laptop, klik 'Lupakan', lalu sambungkan kembali dengan memasukkan kata sandi secara teliti.",
                solution2Title = "Restart Router & Perangkat",
                solution2Desc = "Matikan router dan perangkat Anda selama 1 menit untuk mengosongkan cache DHCP IP address yang mungkin bertabrakan.",
                solution3Title = "Periksa Huruf Besar/Kecil Kata Sandi",
                solution3Desc = "Pastikan CapsLock tidak aktif dan periksa stiker di bawah router jika Anda belum pernah mengubah kata sandi default pabrik."
            )

            "Sering terputus" -> DiagnosisResult(
                possibleCause = "Kemungkinan adaptor daya router mengalami penurunan voltase, interferensi kanal frekuensi tetangga, atau lease time IP terputus.",
                probability = "Sedang",
                solution1Title = "Pastikan Colokan Listrik Router Kencang",
                solution1Desc = "Goyangan kecil pada colokan adaptor router dapat menyebabkan router restart berulang-ulang tanpa disadari.",
                solution2Title = "Pindah ke Frekuensi 5GHz",
                solution2Desc = "Jika berada dalam satu ruangan dengan router, sambungkan ke nama WiFi berakhiran '_5G' untuk menghindari tabrakan kanal yang padat.",
                solution3Title = "Matikan Fitur Hemat Daya Adaptor WiFi",
                solution3Desc = "Di pengaturan Windows/HP, pastikan mode hemat daya baterai tidak mematikan modul WiFi saat layar mati."
            )

            "Terhubung tanpa internet" -> DiagnosisResult(
                possibleCause = "Kemungkinan koneksi fisik kabel serat optik dari tiang mengalami redaman tinggi atau server gateway ISP sedang melakukan pembaruan rute.",
                probability = "Tinggi",
                solution1Title = "Periksa Lampu LOS & PON pada Modem",
                solution1Desc = "Jika lampu 'LOS' berkedip merah, ini menandakan kabel optik terputus atau tidak menerima sinyal cahaya dari pusat. Segera lapor teknisi.",
                solution2Title = "Restart Router dengan Benar",
                solution2Desc = "Cabut adaptor router dari stopkontak, diamkan 30 detik, lalu tancapkan kembali hingga seluruh lampu hijau menyala tenang.",
                solution3Title = "Hubungi Layanan Teknisi Resmi",
                solution3Desc = "Jika lampu hijau normal namun tetap tidak bisa browsing setelah 15 menit, hubungi teknisi untuk refresh sesi jaringan dari sistem pusat."
            )

            "Lampu router bermasalah" -> DiagnosisResult(
                possibleCause = "Kemungkinan sinyal optik drop (LOS merah berkedip), kabel patchcord kuning tertekuk, atau catu daya adaptor tidak stabil.",
                probability = "Tinggi",
                solution1Title = "Arti Lampu: LOS Merah Berkedip",
                solution1Desc = "Lampu LOS merah berkedip artinya modem tidak menerima sinyal fiber dari tiang kabel luar. Ini biasanya terjadi akibat pohon tumbang atau kabel putus.",
                solution2Title = "Periksa Kabel Kuning Kecil",
                solution2Desc = "Pastikan kabel kuning (patchcord) yang tertancap di bagian bawah router tidak tertekuk patah atau terjepit pintu. JANGAN mencabut ujung kaca optik.",
                solution3Title = "Jangan Membuka Casing Router",
                solution3Desc = "Demi keamanan dari sinar laser serat optik tak kasat mata, jangan menatap lubang konektor dan jangan membuka modem. Panggil teknisi kami untuk perbaikan."
            )

            "Ping tinggi / Lag game" -> DiagnosisResult(
                possibleCause = "Kemungkinan kapasitas saluran internet sedang padat (peak hours), rute jaringan game server melalui jalur yang jauh, atau interferensi sinyal WiFi yang menyebabkan packet loss.",
                probability = "Tinggi",
                solution1Title = "Gunakan Koneksi Kabel LAN",
                solution1Desc = "Sambungkan laptop/PC ke router menggunakan kabel Ethernet. Koneksi kabel mengurangi latency 5-10ms dan menghilangkan interferensi sinyal udara.",
                solution2Title = "Prioritaskan Perangkat di Router (QoS)",
                solution2Desc = "Masuk ke pengaturan router (192.168.1.1), aktifkan fitur QoS (Quality of Service), dan prioritaskan perangkat gaming agar mendapat alokasi bandwidth lebih besar.",
                solution3Title = "Ganti DNS ke Server Tercepat",
                solution3Desc = "Ubah DNS ke 1.1.1.1 (Cloudflare) atau 8.8.8.8 (Google) di pengaturan jaringan untuk mempercepat resolusi nama domain game dan mengurangi lookup latency."
            )

            "Masalah lainnya" -> DiagnosisResult(
                possibleCause = "Kendala ini memerlukan informasi lebih lanjut untuk diidentifikasi secara spesifik. Berdasarkan jawaban Anda, kemungkinan terdapat gangguan pada konfigurasi perangkat atau jaringan.",
                probability = "Sedang",
                solution1Title = "Lakukan Restart Lengkap",
                solution1Desc = "Matikan perangkat dan router selama 1 menit penuh, kemudian hidupkan kembali. Langkah ini sering menyelesaikan 60% gangguan teknis ringan.",
                solution2Title = "Periksa Pembaruan Sistem & Driver",
                solution2Desc = "Pastikan sistem operasi dan semua driver perangkat (terutama driver jaringan & grafis) telah diperbarui ke versi terbaru yang stabil.",
                solution3Title = "Hubungi Teknisi untuk Asesmen Lanjutan",
                solution3Desc = "Jika masalah berlanjut setelah langkah dasar, gunakan tombol di bawah untuk terhubung dengan teknisi kami. Kami siap membantu diagnosa lebih mendalam."
            )

            else -> DiagnosisResult(
                possibleCause = "Kemungkinan terdapat ketidaksesuaian pengaturan sistem perangkat lunak atau gangguan koneksi intermiten.",
                probability = "Sedang",
                solution1Title = "Restart Perangkat Secara Aman",
                solution1Desc = "Matikan sistem secara normal, tunggu 30 detik, lalu hidupkan kembali untuk menyegarkan memori sementara.",
                solution2Title = "Periksa Pembaruan Sistem",
                solution2Desc = "Pastikan sistem operasi dan driver pendukung perangkat telah diperbarui ke versi stabil.",
                solution3Title = "Konsultasi ke Teknisi Resmi",
                solution3Desc = "Jika langkah dasar belum membuahkan hasil, hubungi teknisi TechCare untuk panduan interaktif lebih lanjut."
            )
        }
    }
}
