## Kotlin Documentation and Comment Guidelines

Aturan ini hanya mengatur penulisan dan pemeliharaan dokumentasi serta komentar pada kode Kotlin.

1. **Pemeliharaan KDoc:** Jika mengubah fungsi yang sudah memiliki KDoc (`/** ... */`), periksa dan perbarui KDoc tersebut agar tetap sesuai dengan implementasi terbaru. Kewajiban ini hanya berlaku untuk KDoc yang sudah ada pada fungsi tersebut.

2. **Tidak Membuat KDoc Baru:** Jangan menambahkan KDoc (`/** ... */`) pada fungsi, class, atau kode baru. Jangan pula membuat KDoc pada kode yang sebelumnya belum memilikinya hanya demi menjaga konsistensi dokumentasi.

3. **KDoc Singkat dan Jelas:** Gunakan KDoc yang ringkas, langsung menjelaskan tujuan atau tanggung jawab kode. Hindari penjelasan panjang, pengulangan informasi yang sudah jelas dari kode, serta daftar proses yang tidak diperlukan.

4. **Dokumentasi Parameter:** Gunakan `@param` dan `@return` dan lainnya jika diperlukan untuk menjelaskan parameter atau nilai kembalian.

5. **Contoh Format KDoc:** Gunakan contoh berikut sebagai acuan gaya, struktur, dan panjang dokumentasi yang diharapkan:

```kotlin
/**
 * Menjalankan seluruh seeder data aplikasi secara berurutan,
 * mulai dari User, Chat, Notifikasi, Produk, Servis, WiFi, hingga Keluhan.
 *
 * @param onFinished Callback ketika proses seeder selesai.
 * @param onError Callback ketika terjadi kegagalan pada proses seeder tertentu,
 *                dengan pesan kesalahan sebagai parameter.
 */
```

6. **Komentar Biasa Diperbolehkan:** AI Agent boleh menambahkan komentar biasa menggunakan `//`, seperti `// NOTE:`, `// TODO:`, atau komentar lainnya jika memang diperlukan untuk menjelaskan bagian kode yang kurang jelas. Komentar ini bersifat opsional.

7. **Dokumentasi Harus Akurat:** Pastikan KDoc yang diperbarui maupun komentar yang ditambahkan sesuai dengan perilaku kode sebenarnya.

8. **Hindari Perubahan yang Tidak Perlu:** Jangan mengubah, menghapus, atau menambahkan dokumentasi dan komentar tanpa alasan yang relevan dengan perubahan kode.

9. **Jaga Konsistensi:** Gunakan bahasa Indonesia yang mudah dipahami dan pertahankan gaya dokumentasi atau komentar yang sudah digunakan dalam proyek.

## Tempat untuk Guidelines Lainnya
