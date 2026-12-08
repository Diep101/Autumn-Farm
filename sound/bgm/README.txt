THƯ MỤC NHẠC NỀN (Bgm)
=======================

Game tự chọn bài theo giờ + thời tiết (Game.updateBgm):
  06:00 - 18:30, nắng  ->  dayTime        (sound/dayTime.wav)
  06:00 - 18:30, mưa   ->  dayRainTime    (sound/dayRainTime.wav)
  18:30 - 06:00, nắng  ->  nightTime      (sound/nightTime.wav)
  18:30 - 06:00, mưa   ->  nightRainTime  (sound/nightRainTime.wav)

Bgm tìm file theo thứ tự:
  sound/bgm/<tên>.wav   ->   sound/<tên>.wav
nên 4 bài trên đang để ở sound/ là dùng được ngay (không cần chuyển vào đây).
Muốn gom gọn thì chuyển chúng vào thư mục này, tên file giữ nguyên.

Cách dùng (gọi ở đâu cũng được, không block vòng lặp game):
  Bgm.start("dayTime");              // phát lặp mãi, âm lượng hiện tại
  Bgm.start("nightTime", 0.35);      // đổi bài + đặt âm lượng 0..1
  Bgm.setVolume(0.3);                // chỉnh âm lượng khi đang phát
  Bgm.stop();                        // tắt nhạc nền
  Bgm.preload("nightTime");          // đọc sẵn, chuyển bài không phải chờ
  Bgm.isPlaying() / current() / volume()

Lặp liền mạch: cả bài nạp vào bộ nhớ, Clip.loop(LOOP_CONTINUOUSLY) tự nối mẫu khi
hết bài -> không khoảng lặng/khựng ở điểm nối. Gọi start() đúng bài đang phát thì
KHÔNG chơi lại từ đầu, chỉ chỉnh âm lượng.

Âm lượng: chỉnh MỘT chỗ - hằng số Bgm.VOLUME (mặc định 0.5) trong farm/audio/Bgm.java,
áp cho cả 4 bài. Lúc ngủ trong nhà game tự dùng Bgm.VOLUME * 0.5.

Liên quan tới giấc ngủ (xem Game.startSleep / Game.updateSleep):
  - Vào nhà đi ngủ : nhạc nền nhỏ còn VOLUME*0.5 (background) + Sfx.doorClose()
  - Sáng hôm sau   : Sfx.doorOpen() + Sfx.beginDay()  (kêu CÙNG LÚC, gà gáy nằm trong beginDay)
                     ->  cửa mở xong (0,52 s) thì màn hình sáng dần 1 s
                     ->  nhạc nền ngày mới bật lại ở VOLUME

Lưu ý về file:
- Tốt nhất là WAV PCM 16-bit mono 22050 Hz; file stereo / tần số khác vẫn chạy
  (WavFile tự ép về chuẩn). 32 s nhạc ≈ 1,4 MB bộ nhớ sau khi chuẩn hoá.
- Cắt file sao cho đầu và cuối "liền" nhau (biên độ gần nhau, cùng nhịp) thì điểm
  lặp mới thật sự mượt; cắt giữa sóng thì tai vẫn nghe tiếng "tách" nhỏ mỗi vòng.
- File .mov / .mp3 / .m4a phải đổi sang wav trước:
  ffmpeg -i nhac.mov -vn -ac 1 -ar 22050 -c:a pcm_s16le day.wav
