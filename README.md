# VaultSnipe (Fabric, client-only)

Helper untuk Vault dan Ominous Vault di trial chamber. Target: Minecraft 26.1 - 26.3, Fabric Loader 0.20.1+, butuh Fabric API.

## Pakai
- `/vaultsnipe` : buka GUI. Nyalakan **Auto-klik**, lalu pilih item incaran per jenis vault.
- `/vaultsnipe toggle` : nyala/mati-kan auto-klik cepat.
- `/vaultsnipe stats` : statistik sesi ini. `/vaultsnipe reset` : reset statistik.

Mod mengklik vault yang sedang kamu tatap, tapi hanya kalau:
1. Auto-klik ON,
2. vault sedang aktif dan item yang tampil ada di daftar ON,
3. kamu memegang key yang benar (Trial Key untuk Vault, Ominous Trial Key untuk Ominous Vault).

Semua toggle default OFF. Pengaturan: `config/vaultsnipe.json`.

## Penting: ini juga alat uji
Menurut wiki Minecraft, item yang berputar di vault yang menunggu **tidak menentukan** hadiah
(hadiah di-roll terpisah saat key dimasukkan). Karena itu mod ini mencatat setiap klik:
item yang tampil saat klik vs item yang benar-benar keluar, ke `config/vaultsnipe-log.csv`
dan lewat `/vaultsnipe stats`. Kalau klik di saat item incaran tampil memang bekerja, angka
"ikut keluar" akan jauh di atas peluang dasarnya (mis. Heavy Core sekitar 7,5% per Ominous Vault).

## Build
Push ke GitHub, buka tab Actions, unduh artifact `vaultsnipe`. Versi Minecraft untuk build diatur
di `gradle.properties` (`minecraft_version`, `fabric_api_version`).
