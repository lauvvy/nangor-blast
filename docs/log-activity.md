# Log Activity — Nangor Blast

Catatan progres tiap anggota untuk pengumpulan Milestone 2. Formatnya mengikuti spesifikasi (bagian Log Activity), jadi ditulis dalam bahasa Indonesia.

Aturan pengisian:

- Tambahkan satu baris di tabel milik sendiri setiap hari mengerjakan sesuatu.
- **Kegiatan** menyebut ID task dari `TODO.md` bila ada. **Hasil** menyebut apa yang sudah jalan dan bug yang masih ada.
- Jangan menyalin isi milik anggota lain.
- Areli mengekspor dokumen ini menjadi satu PDF pada task `S-08`; keempat anggota tetap mengisi catatan kegiatannya sendiri.

## Laura Paula Gosal / 18225060

| Waktu | Kegiatan | Hasil |
| --- | --- | --- |
| 10 November 2026 | Analisis spesifikasi dan penyusunan dokumen proyek | `PRD.md`, `ARCHITECTURE.md`, `TODO.md`, `WORKFLOW.md`, `DESIGN.md`, `CLAUDE.md`, dan `README.md` dibuat. Belum ada kode. |
| 10 November 2026 | `S-01` scaffold Gradle, Makefile, folder `src`, `config`, `doc` | `make build`, `make test`, `make run`, dan `make clean` jalan di Windows (`mingw32-make`). Build memakai `-Xlint:all -Werror`. Log masuk ke `logs/nangor-blast.log`. Belum dicoba di macOS atau Linux. |
| 10 November 2026 | `S-02` terminal spike dengan JLine 3.30.17 (`make spike`) | Spike membaca tombol tanpa Enter, menggambar peta 14 × 10 pada 20 FPS, dan mencatat jeda antar-tombol. Uji di terminal asli tiap anggota belum dilakukan. |
| 10 November 2026 | `C-01` core types dan contracts | `Position`, `Grid<T>`, `EventBus`, exception, `Entity`, `Player`, `GameWorld`, `GameSystem`, `Command`, `WorldSnapshot`, dan `TestWorlds` selesai. 35 unit test lulus. Menunggu review dari anggota lain. |
| 10 November 2026 | `C-02` game loop dan thread | Fixed timestep 20 tick/detik dengan batas 5 tick catch-up, tiga thread bernama (`input`, `game-loop`, `render`), key bindings dari `config/keybindings.properties`. 49 unit test lulus. Belum dicoba di terminal asli. |
| 10 November 2026 | `C-03` CLI renderer dan HUD | Peta tergambar dengan glyph dan warna dari `DESIGN.md`, dua karakter per tile, sesuai urutan prioritas gambar. HUD menampilkan nyawa, jenis bomb, skor, dan timer yang berubah merah di bawah 30 detik. Hanya sel yang berubah yang ditulis ulang, dan terminal yang terlalu kecil mendapat pesan untuk memperbesar. 58 unit test lulus. Belum dicoba di terminal asli. |
| 10 November 2026 | `C-04` gerak player dan collision | Player bergerak satu tile per langkah sesuai speed, terhalang block, enemy, bomb aktif, dan tepi peta. Gerakan yang ditekan sedikit lebih awal disimpan 0,15 detik. Menabrak enemy mengurangi satu nyawa. 68 unit test lulus. Enemy dan bomb masih memakai pengganti di test. |
| 11 November 2026 | `C-05` MVP-0 walking skeleton | `make run` menyambungkan semua komponen: menu, peta Red Mountain (sementara dari layout bawaan, belum dari file), player berjalan, timer berjalan, pause, dan LOSE saat waktu habis. 79 unit test lulus. Belum dicoba langsung di terminal asli. Format commit diganti ke Conventional Commits dengan ID task sebagai scope. |
| 11 November 2026 | Uji manual `C-05` di Windows Terminal | Peta, HUD, dan prompt tampil tanpa berkedip. Player bergerak dengan WASD dan panah, timer berjalan, pause dan resume berfungsi, dan keluar dari game mengembalikan terminal seperti semula. |
| 11 November 2026 | `C-08` cek WIN dan LOSE | Exit terkunci sampai 5 Normal Enemy dan boss dikalahkan. WIN hanya jika player berdiri di exit yang terbuka. LOSE saat nyawa atau waktu habis. Event `GameEnded` dikirim sekali untuk bonus skor. 84 unit test lulus. Enemy masih memakai pengganti. |
| 11 November 2026 | `C-06` nyawa, invulnerability, dan respawn | Setiap sumber damage mengurangi satu nyawa per aktivasi. Player muncul kembali di titik spawn, atau tile kosong terdekat jika titik spawn ditempati, dan kebal selama 1,5 detik dengan tampilan redup. Saat nyawa habis, game menjadi LOSE. 94 unit test lulus. |
| 11 November 2026 | `C-07` menu, pause, restart, dan game over | Menu utama (Start Game, How to Play, Exit), How to Play yang membaca tombol dari key bindings, pause menu (Resume, Restart, Main Menu), dan layar game over dengan skor akhir. Input yang tidak valid menampilkan pesan error. Restart membuat game baru dari awal. Menahan tombol pause hanya mengubah pause sekali. 106 unit test lulus. Belum dicoba di terminal asli. |
| 17 November 2026 | `S-05` class diagram bagian Laura | Membuat `docs/diagram/Class Diagram Core, Model, Engine, Input dan CLI.drawio` dengan empat halaman: model dasar dan tipe nilai, event dan exception, aplikasi dan engine, serta input dan tampilan CLI. Nama dan relasi dicocokkan dengan kode saat ini; GUI yang belum diimplementasikan tidak dimasukkan. |
| 17 November 2026 | `S-05` integrasi empat class diagram | Menggabungkan langsung diagram core/model/engine/input/CLI, enemy/boss, map/mapio, dan Markdown Marshall ke `docs/diagram/Class Diagram Nangor Blast.drawio`. Kelas bersama disatukan pada halaman keseluruhan; enam halaman detail menggunakan definisi yang sama. Kelas dan anggota yang belum ada di kode ditandai sebagai rancangan. Diagram sumber tetap disimpan. |
| 17 November 2026 | `S-05` pemeriksaan ulang integrasi diagram | Mencocokkan atribut, signature method, generic, serta inheritance dengan hasil parsing Java. Memperbaiki kontrak strategi gerak dan pemisahan implementasi/rancangan; ScoreSystem tetap berbasis event. Memvalidasi XML, referensi relasi, konsistensi antarhalaman, dan batas kotak kelas. Menghapus file gabungan lama setelah integrasi ulang dari empat sumber. Atribut dan method ditampilkan pada halaman utama serta kelas referensi di halaman detail; ukuran kotak dan tata letak disesuaikan agar isinya terlihat. |
| 19 November 2026 | Pembaruan pemilik tugas | Mengembalikan susunan tugas semula, lalu mengalihkan M-01/M-02/M-05 ke Laura, M-03/M-04/X-03 ke Marshall, dan M-06/S-07/S-08 ke Ilham. ID, isi, status, branch, dependency, dan deadline tugas tetap. Pembagian peran dan reviewer diselaraskan. |
| 19 November 2026 | Koreksi penanggung jawab S-08 | Activity log PDF dialihkan ke Laura sesuai koreksi pembagian tugas. Tugas lain beserta ID, isi, status, branch, dan deadline tetap. |
| 30 November 2026 | `M-01` integrasi penyelarasan diagram dengan versi terbaru main | Membawa `MapLoader`, `EntityFactory`, `MapValidator`, dan terrain `GameMap` ke checkout berbasis main. Tes Red Mountain memakai Normal Enemy dan Hades produksi dan memeriksa posisi setiap entitas. Lava masih memakai tile tes dorman. Clean build JDK 21 berhasil dengan 240 tes lulus, termasuk 60 tes mapio dan 5 tes terrain. Perubahan siap direview. |
| 1 Desember 2026 | `M-02` validasi map Red Mountain | Memeriksa ukuran 14 × 10, jumlah dan posisi spawn, serta jalur menuju boss dan exit. Validator mencari tempat pemasangan bom yang memungkinkan player mundur dari ledakan, memperhitungkan jenis block, dan mengizinkan lintasan lava di antara erupsi. File yang ditolak menyertakan path dan aturan yang gagal. Clean build JDK 21 berhasil dan 258 tes lulus, termasuk 18 tes validator. Integrasi pemuatan file di CLI mengikuti C-09. |

## Marshall Farrell Attalla K / 18225062

| Waktu | Kegiatan | Hasil |
| --- | --- | --- |
| 12 Nov 2026 | B-01 Bomb base dan Normal Bomb (`feat/B-01-normal-bomb`) | `Bomb`, `NormalBomb`, `BombFactory`, `BombSystem` selesai; 8 test lulus. Kapasitas masih kembali saat bom meledak, dipindah ke akhir Explosion di B-02. |
| 12 Nov 2026 | B-03 tiga jenis Block (`feat/B-03-blocks`) | `Block`, `IndestructibleBlock`, `DestructibleBlock`, `ReinforcedBlock` selesai; 8 test lulus. `#` di `TestWorlds` sekarang `IndestructibleBlock`. Drop Power-Up dari Destructible Block menyusul di B-07. |
| 15 Nov 2026 | S-02 terminal spike dan class diagram S-05 (`docs/marshall-spike-class-diagram`) | Spike jalan di terminal Claude desktop (`xterm-256color`): key terbaca tanpa Enter, tidak flicker, key release tidak dilaporkan, dua key ditahan hanya key terakhir yang berulang. Class diagram package bomb, explosion, block, power-up ditulis di `docs/diagram/class-diagram-marshall.md`. |
| 15 Nov 2026 | B-02 Explosion (`feat/B-02-explosion`) | `Explosion` dan `ExplosionSystem` selesai: pusat dan empat lengan, durasi 0,5 detik, berhenti di block, damage sekali per target, bomb lain ikut terpicu. Kapasitas bomb sekarang kembali saat ledakan selesai. 12 test lulus. |
| 15 Nov 2026 | Update progres dokumen (`docs/marshall-progress`) | B-02 ditandai Done setelah merge PR #15. F04 dicentang di `CLAUDE.md`. Catatan "As built" untuk B-01, B-03, dan B-02 ditambahkan di `ARCHITECTURE.md`. |
| 20 Nov 2026 | B-04 Pumped Bomb dan pemilihan jenis bomb (`feat/B-04-pumped-bomb`) | Perilaku Pumped Bomb dan pemilihan jenis bomb sudah masuk lewat revisi bomb spesifikasi 1.2. Menambahkan `PumpedBombTest` (7 test) lewat `PlayerSystem`, `BombSystem`, dan `ExplosionSystem` asli: fuse 4,5 detik, jangkauan `blastRange + 2` maksimal 7, Reinforced Block hancur, damage 2, pemilihan hanya berlaku untuk bomb berikutnya, dan diabaikan saat pause. 179 test core/model/engine/mapio/input lulus di Ubuntu dengan JDK 21. `CliInputTest` hang dan 3 test `CliRendererTest` gagal di Linux (bukan dari branch ini). |
| 1 Des 2026 | B-04 ditandai Done | Ditandai Done tanpa review Ilham karena mendekati deadline. Semua kriteria selesai sudah dicakup `PumpedBombTest`, dan 240 test lulus di Windows dengan JDK 21. |
| 1 Des 2026 | B-07 Power-Up (`feat/B-07-powerups`) | `PowerUp`, `PowerUpType`, dan `PowerUpSystem` selesai. Destructible Block yang hancur punya peluang 30% menjatuhkan satu dari lima jenis Power-Up. Block terakhir pasti menjatuhkan Remote Detonator kalau belum pernah ada. Hanya player yang bisa mengambil, dan efek tetap ada setelah kehilangan nyawa. `PowerUpSystemTest` 11 test, total 240 test lulus. |
| 1 Des 2026 | B-08 Score (`feat/B-08-score`) | `ScoreSystem` mendengarkan `EnemyDefeated` dan `GameEnded`. Normal Enemy 100, Hades 500, dan saat WIN saja ada bonus 100 per nyawa dan 10 per detik sisa. `ScoreSystemTest` 5 test, total 245 test lulus. |
| 1 Des 2026 | B-05 Remote Bomb (`feat/B-05-remote-bomb`) | Perilaku sudah ada dari revisi bomb spesifikasi 1.2. Menambahkan `RemoteBombTest` (4 test): Remote ditolak sebelum Remote Detonator, tidak punya fuse, detonate meledakkan semua Remote Bomb milik player tanpa memicu Normal Bomb, dan detonate tanpa Remote Bomb aktif tidak berbuat apa-apa. Total 249 test lulus. |
| 1 Des 2026 | B-06 Chain reaction terbatas (`feat/B-06-chain-reaction`) | Menambahkan `ChainReactionTest` (2 test): semua tile yang bisa dilewati diisi bomb, satu dipicu, dan satu kali update menghabiskan semua bomb dengan tepat satu ledakan per bomb, di map 7 × 5 dan 21 × 21. Total 251 test lulus. |
| 1 Des 2026 | X-02 Bomb Kick (`feat/X-02-bomb-kick`) | Aksi baru `KICK` (tombol K) menendang bomb di depan player sesuai arah hadap. Bomb meluncur 8 tile per detik sampai menabrak block, batas map, bomb lain, player, atau enemy, dan fuse tetap berjalan. `BombKickTest` 7 test, total 258 test lulus. |
| 1 Des 2026 | X-04 Local Multiplayer (`feat/X-04-local-multiplayer`) | Mode dua pemain co-op lewat `make run-2p`. Player 2 muncul di samping player 1 dengan tombol sendiri (TFGH, Y, U, O, 7 8 9). Nyawa, bomb, dan power-up per pemain; skor dan timer bersama; LOSE saat kedua pemain habis nyawa; WIN saat salah satu pemain sampai exit. `LocalMultiplayerTest` 14 test mencakup delapan aturan B04, total 272 test lulus. Uji tekan bersamaan di GUI belum bisa karena GUI belum ada. |
| 2 Des 2026 | Review M-01 dan M-02, update status pembagian tiga kontributor (`docs/rebalance-three-contributors`) | M-02 sudah memuat semua commit M-01; percobaan merge ke `main` lolos build dengan 303 test, konflik hanya di `docs/TODO.md`. Status di branch pembagian disamakan dengan `main`, dan pemilik S-07 (Ilham), S-08 (Laura), serta X-03 (Marshall) disesuaikan dengan tabel pembagian. |
| 2 Des 2026 | M-03 siklus Lava Tile (`feat/M-03-lava-cycle`) | Branch ini menggabungkan M-02 (sudah direview) supaya bisa memakai `Tile`. `LavaTile` berputar DORMANT 3 detik, WARNING 1 detik, ERUPTING 1 detik, semua tile bersamaan, dan berhenti saat pause. `HazardSystem` terdaftar di langkah 4. Map sementara sekarang memakai lava asli. `LavaCycleTest` 8 test, total 311 test lulus. |
| 2 Des 2026 | M-04 damage lava dan tile peringatan (`feat/M-04-lava-damage`) | `HazardSystem` menandai tile lava sebagai peringatan selama WARNING dan mengurangi nyawa player yang berdiri di atasnya saat ERUPTING, maksimal satu nyawa per erupsi. Player yang kebal dan enemy tidak terluka; kedua player bisa terkena saat co-op. `LavaDamageTest` 10 test, total 321 test lulus. |

## Muhammad Ilham Malik Amrullah / 18225022

| Waktu | Kegiatan | Hasil |
| --- | --- | --- |
| 11 November 2026 | E-01 Patrol Enemy | `Enemy`, `MovementBehavior`, `Normal Enemy`, `PatrolBehavior` |
| 15 November 2026 | E-01 Patrol Enemy | `EnemySytem`, `GameFactory` |
| 17 November 2026 | `S-05` class diagram paket enemy dan boss | Membuat dua class diagram di draw.io. Paket enemy: `Enemy`, `NormalEnemy`, `MovementBehavior`, `PatrolBehavior`, `ChaseBehavior`, `EnemySystem`. Paket boss: `Boss`, `Hades`, `BossPhase`, `BossSystem`, `AttackPattern` dengan empat serangan. Kontrak dari C-01 yang dipakai ikut digambar. Nama serangan, field, dan method masih rancangan dan bisa berubah saat implementasi. |
| 17 November 2026 | `S-05` class diagram paket map dan mapio | Ilham membuat `docs/diagram/Class Diagram Map.drawio` dengan dua halaman: Map package dan Mapio package. File diagram ditambahkan ke folder diagram tanpa mengubah isinya. |
| 22 November 2026 | `E-02` Chase Enemy dan tes | Menambah `ChaseBehavior` dengan BFS, `ChaseState`, dan `ChaseBehaviorTest`. Tes hijau. Belum direview dan belum dicoba di terminal sungguhan. |
| 22 November 2026 | `E-03` kontak musuh dan kekalahan musuh | Menambah `Damageable`, `health`, dan `takeDamage` ke `NormalEnemy`. `EnemySystem` melukai player saat musuh melangkah ke tilenya, menonaktifkan musuh yang kalah, dan mengirim `EnemyDefeated` sekali. 6 tes `EnemySystemTest` hijau. Belum direview dan belum dicoba di terminal sungguhan. |
| 24 November 2026 | `E-04` Boss Framework | Menambah `Boss`, `AttackPattern`, `BossPhase`, dan `BossAttackState` dan sudah lolos `compileJava`. |
| 25 November 2026 | `E-04` `BossSystem` dan tes `BossSystemTest` | Menambah `BossSystem` dan 5 tes `BossSystemTest`, semuanya hijau. Memperbaiki `Boss.java` yang lupa memeriksa kondisi rentan (tanda `!` pada `isVulnerable`) sehingga boss yang belum rentan tetap terluka. Memperbaiki tes yang salah, boss sudah berada di cooldown sejak dibuat. Belum direview dan belum dicoba di terminal sungguhan. |
| 28 November 2026 | `E-05` Hades phase 1 | Menambahkan method di `Boss`, menambah `AttackTiles`, `HeavyPunch`, `SpinAttack`, `GroundSlam`, `BeamAttack`, `Hades`, dan `HadesAttackTes` untuk serangan fase 1. |
| 28 November 2026 | `E-06` Hades phase 2 | Mengubah `tiles` di `HeavyPunch`, `SpinAttack`, `GroundSlam`, dan `BeamAttack` untuk disesuaikan dengan fase 2. Menambah 4 tes di `HadesAttackTes` untuk serangan hades fase 2. |
| 28 November 2026 | `E-07` tes serangan boss berhenti di blok | Menambah tes `straightAttackStopsAtABlock` di `BossSystemTest`. |
| 29 November 2026 | `E-07` tes blokir dan tile peringatan | Menambah tes serangan lurus berhenti di blok, serangan boss tidak merusak blok, dan tile peringatan ada tepat 1 detik di `BossSystemTest`. |
| 1 Desember 2026 | `M-06` layar How to Play dan README | Menambah kontrol menu di layar How to Play dan 2 tes `GameFlowTest`. Memperbarui tabel fitur di `README.md`. Tes hijau. Belum dilihat di terminal sungguhan. |

## Areli Matthew Widodo / 18225102

| Waktu | Kegiatan | Hasil |
| --- | --- | --- |
| | | |
