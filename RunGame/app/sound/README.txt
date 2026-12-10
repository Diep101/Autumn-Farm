THƯ MỤC ÂM THANH (Sfx)
========================

Bỏ file .wav vào đây, đặt đúng tên bên dưới -> game tự dùng file thay cho âm 8-bit
tự tổng hợp. Thiếu file nào thì hiệu ứng đó vẫn kêu bằng âm synth như cũ, game
không báo lỗi.

Tên file cần dùng (chữ thường, đúng từng chữ):
  coin.wav      - nhận vàng: bán hàng, giao đơn, câu được cá, thưởng nhiệm vụ
  pick.wav      - thu hoạch cây, thu trứng/sữa/len, nhận đơn, click chọn ô
  till.wav      - cuốc đất
  water.wav     - tưới nước
  plant.wav     - gieo hạt, ăn nông sản, cho vật nuôi ăn, chọn hạt giống
  error.wav     - thao tác không hợp lệ (không đủ vàng, ô đã có cây, hết thể lực...)
  levelUp.wav   - lên cấp, mở khoá khu, nâng cấp cần câu
  cast.wav      - bắt đầu thả câu
  bite.wav      - cá cắn câu

Định dạng nên dùng: WAV PCM 16-bit, mono, 22050 Hz (dài 0,1 - 1 giây).
File stereo hay tần số khác vẫn chạy: Sfx tự đọc và ép về PCM mono 22050 Hz.

Nếu đang có file .mov / .mp3 / .m4a: Java không đọc trực tiếp được, phải đổi sang wav:
  ffmpeg -i ban-goc.mov -vn -ac 1 -ar 22050 -c:a pcm_s16le coin.wav

Âm lượng: mỗi hiệu ứng phát ở 0..1 (0 = im lặng, 1 = lớn nhất), mặc định là 1.
Muốn chỉnh to nhỏ thì sửa tham số volume trong Sfx, ví dụ:
  play("error", 0.5, 200, 120);      // nhỏ hơn một nửa
  play("coin", 988, 60, 1319, 110);  // không truyền volume -> mặc định 1

Lưu ý:
- Thư mục này được tìm theo thư mục chạy game (cùng chỗ với run.bat).
- File chỉ đọc 1 lần rồi cache trong bộ nhớ; muốn nạp lại thì khởi động lại game
  (hoặc gọi Sfx.reload()).
- Có thể đặt file trong thư mục con và gọi kèm đường dẫn, ví dụ:
  play("Animal/chicken1", 1000, 60);   ->  sound/Animal/chicken1.wav
  play("Fishing/fishBite", 880, 60);   ->  sound/Fishing/fishBite.wav

NHẠC NỀN (Bgm) - xem thêm bgm/README.txt
---------------------------------------
Nhạc nền lặp mãi, dùng class Bgm (chỉ phát 1 bài tại một lúc):
  Bgm.start("Enviroment/dayTime");      // sound/Enviroment/dayTime.wav, lặp liền mạch
  Bgm.start("Enviroment/rain", 0.35);   // đổi bài + âm lượng 0..1
  Bgm.setVolume(0.6);                   // chỉnh âm lượng khi đang phát
  Bgm.stop();                           // tắt nhạc nền
Bgm tìm file theo thứ tự: sound/bgm/<tên>.wav -> sound/<tên>.wav
