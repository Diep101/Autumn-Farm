# Vườn Thu - Autumn Farm (Java OOP)

Game nông trại pixel-art mùa thu viết bằng **Java thuần (Swing/AWT)** - không cần thư viện ngoài, không cần file ảnh:
toàn bộ hình ảnh (nhân vật, nhà, cây, vật nuôi...) và âm thanh 8-bit đều được **vẽ / tổng hợp bằng code**
(âm thanh có thể thay bằng file `.wav` riêng - xem [Âm thanh](#âm-thanh)).

![bản đồ](docs/ban-do.png)

## Cách chạy

**JDK 17 trở lên**:

| Cách | Lệnh |
|---|---|
| Windows (người chơi) | bấm đúp **`VuonThu.exe`** - cần cài Java 17+ ([adoptium.net](https://adoptium.net)); hoặc đặt JRE vào thư mục `jre\` cạnh file .exe để chạy không cần cài Java |
| Windows (lập trình) | bấm đúp `run.bat` (biên dịch từ `src/` rồi chạy) |
| Linux / macOS | `./run.sh` |
| Chạy file jar dựng sẵn | `java -jar AutumnFarm.jar` |
| Thủ công | `javac -encoding UTF-8 -d out $(find src -name "*.java")` rồi `java -cp out farm.Main` |

Cửa sổ có thể phóng to / thu nhỏ tuỳ ý (tự co giãn, giữ tỉ lệ 16:9).

**Máy chưa tải JDK**: tải thư mục RunGame rồi chạy file .exe trong thư mục

## Âm thanh

Mặc định mọi hiệu ứng được **tổng hợp bằng code** (sóng sin/vuông 8-bit) nên game chạy được mà không cần file nào.
Muốn dùng file âm thanh riêng: bỏ `.wav` vào thư mục **`sound/`** (nằm cạnh `VuonThu.exe` / `run.bat`), đúng tên:

| File | Khi nào kêu |
|---|---|
| `coin.wav` | nhận vàng: bán hàng, giao đơn, thưởng nhiệm vụ |
| `pick.wav` | thu hoạch, thu trứng/sữa/len, nhận đơn, click chọn ô |
| `harvest.wav` | thu hoạch cây |
| `till.wav` · `water.wav` · `plant.wav` | cuốc đất · tưới nước · gieo hạt / cho vật nuôi ăn / đổ thức ăn vào máng |
| `error.wav` | thao tác không hợp lệ (thiếu vàng, ô đã có cây, hết thể lực...) |
| `levelUp.wav` | lên cấp, mở khoá khu |
| `fishBite.wav` · `FishHit.wav` · `fishEscape.wav` | cá cắn câu · kéo trúng cá · cá thoát |
| `openUi.wav` · `closeUi.wav` · `toolSwap.wav` | mở / đóng bảng · đổi công cụ |
| `doorOpen.wav` · `doorClose.wav` · `beginDay.wav` | mở / đóng cửa nhà · sáng ngày mới (có tiếng gà gáy) |
| `footStep.wav` | bước chân của người chơi |
| `Animal/chicken1-3.wav`, `sheep1-5.wav`, `cow1-3.wav` | tiếng vật nuôi, to nhỏ theo khoảng cách tới chuồng (lớp `SoundService`) |

- Các file `buy.wav`, `sell.wav`, `eat.wav`, `questcomplete.wav`, `tinh.wav` trong `sound/` hiện **chưa được code gọi tới** (dành sẵn để gắn thêm sau).
- Thiếu file nào thì hiệu ứng đó tự quay về âm synth, game không báo lỗi.
- Khuyến nghị WAV **PCM 16-bit, mono, 22050 Hz**, dài 0,1-1 s (file stereo hay tần số khác vẫn chạy: `Sfx` tự ép về chuẩn).
- Java **không đọc trực tiếp** `.mov` / `.mp3` / `.m4a`, phải đổi trước, ví dụ:
  `ffmpeg -i goc.mov -vn -ac 1 -ar 22050 -c:a pcm_s16le sound/coin.wav`
- Mỗi file chỉ đọc một lần rồi giữ trong bộ nhớ; muốn nạp lại thì khởi động lại game (hoặc gọi `Sfx.reload()`).
- Game tìm file trong classpath trước, rồi tới thư mục `sound/` ở **thư mục đang chạy** - `VuonThu.exe` và `run.bat` đã tự chuyển về đúng thư mục game.
- Âm lượng từng hiệu ứng: **0 = im lặng, 1 = lớn nhất, mặc định 1** - chỉnh ở `Sfx.play("tên", volume, ...)`.
- Các hiệu ứng phát bằng **`Clip` mở sẵn**: mỗi lần kêu chỉ là `stop -> setFramePosition(0) -> start()`,
  **không mở line, không `drain()`**, nên độ trễ ~**35-40 ms** (kiểu cũ - mở `SourceDataLine` mới cho mỗi
  tiếng - là 200-500 ms khi bấm dồn dập). Mỗi hiệu ứng giữ tối đa 2 bản sao để 2 tiếng cùng loại chồng nhau.
- `Sfx.preload()` được gọi khi tạo `Game` để mở sẵn các hiệu ứng. Lưu ý: tiếng **đầu tiên** sau khi
  mở game vẫn có thể trễ ~0,5 s một lần (DirectSound khởi động thiết bị), các tiếng sau đều ~35 ms.

### Nhạc nền (BGM)

Nhạc nền dài, lặp mãi dùng class `Bgm` (chỉ phát **một** bài tại một lúc) - tách riêng khỏi `Sfx`:

| Gọi | Tác dụng |
|---|---|
| `Bgm.start("dayTime", 0.35)` | đổi bài + đặt âm lượng 0..1 |
| `Bgm.setVolume(0.6)` | chỉnh âm lượng khi đang phát (không restart bài) |
| `Bgm.stop()` | tắt nhạc nền |
| `Bgm.preload("nightTime")` | đọc sẵn để lúc chuyển bài không phải chờ |
| `Bgm.isPlaying()` · `Bgm.current()` · `Bgm.volume()` | xem trạng thái |

Game **tự chọn nhạc nền** theo giờ + thời tiết ([`Game.updateBgm()`](<AutumnFarm/src/farm/core/Game.java#L393>)):

| Thời điểm | Bài được phát |
|---|---|
| 06:00 - 18:30, nắng | `sound/dayTime.wav` |
| 06:00 - 18:30, mưa | `sound/dayRainTime.wav` |
| 18:30 - 06:00, nắng | `sound/nightTime.wav` |
| 18:30 - 06:00, mưa | `sound/nightRainTime.wav` |

Hai mốc ngày/đêm dùng chung với icon mặt trời/mặt trăng trên HUD (6:00 và 18:30, xem
[`Game.java#L384-L391`](<AutumnFarm/src/farm/core/Game.java#L384-L391>)).

**Âm lượng nhạc nền: một chỗ duy nhất** - [`Bgm.VOLUME`](<AutumnFarm/src/farm/audio/Bgm.java#L52-L57>)
(`public static final double`, mặc định `1`, áp cho cả 4 bài). Lúc ngủ trong nhà tự dùng
`Bgm.VOLUME * 0.5`.

**Đi ngủ** (`E` ở cửa nhà): nhạc nền hạ xuống `VOLUME * 0.5` làm background trong nhà + `Sfx.doorClose()`
([`Game.startSleep()`](<AutumnFarm/src/farm/core/Game.java#L344-L351>)). Sáng hôm sau:
màn hình tối dần 1 s → **đen 1 s** ([`MORNING_BLACK`](<AutumnFarm/src/farm/core/Game.java#L76-L79>)) →
**`Sfx.doorOpen()` + `Sfx.beginDay()` kêu cùng lúc** (tiếng gà gáy nằm trong `beginDay.wav`) →
cửa mở xong (0,52 s) thì **màn hình sáng dần 1 s** → vào chơi và nhạc nền ngày mới bật lại
([`Game.updateSleep()`](<AutumnFarm/src/farm/core/Game.java#L353-L376>),
[`renderSleep()`](<AutumnFarm/src/farm/core/Game.java#L536>)). Mốc thời gian lấy từ độ dài file thật
(`Sfx.durationMs("doorOpen")`), nên thay file dài/ngắn là hoạt ảnh tự khớp.

Dòng thời gian (giây, tính từ lúc bấm ngủ):

| t | Việc |
|---|---|
| 0,0 | `doorClose`, nhạc nền nhỏ lại, màn hình tối dần |
| 1,0 | đổi ngày (world cập nhật) + tắt nhạc nền, màn hình đen hẳn |
| 2,0 | `doorOpen` + `beginDay` cùng lúc |
| 2,5 | màn hình sáng dần |
| 3,5 | vào chơi, nhạc nền ngày mới bật lại |

- **Âm lượng SFX được "nướng" vào mẫu**, không dùng `FloatControl` nữa, nên phát tiếng động
  không thể làm nhỏ tiếng nhạc nền (trên vài máy, `MASTER_GAIN` của một line lại là volume chung của thiết bị).

- File: đặt trong `sound/bgm/<tên>.wav` (chỉ cần tên) hoặc bất kỳ thư mục con nào của `sound/`
  (ghi đường dẫn tương đối, ví dụ `Enviroment/rain` -> `sound/Enviroment/rain.wav`).
- **Lặp liền mạch**: cả bài được nạp vào bộ nhớ rồi `Clip.loop(LOOP_CONTINUOUSLY)` - máy tự nối mẫu,
  không "phát lại" từ đầu mỗi vòng nên điểm nối không có khoảng lặng/khựng.
- Gọi `Bgm.start` đúng bài đang phát thì **không restart**, chỉ áp âm lượng mới (nên gọi lại vô hại).
- Nhạc nền chiếm bộ nhớ theo độ dài (32 s ≈ 1,4 MB sau khi chuẩn hoá PCM mono 22050 Hz);
  `Bgm.clearCache()` để xoá các bài đã đọc sẵn.

## Điều khiển

| Phím | Tác dụng |
|---|---|
| `W A S D` / mũi tên | Di chuyển (giữ `Shift` để chạy) |
| `Space` | Dùng công cụ lên **ô phía trước** (có khung sáng nhấp nháy) |
| `E` | Nói chuyện / mở cửa hàng / cho vật nuôi ăn / đổ thức ăn vào máng / thu trứng-sữa-len / câu cá / mở bảng giao hàng / đi ngủ |
| Chuột trái | Bấm vào ô đất / NPC / vật nuôi / máng / cửa...: nhân vật tự đi tới rồi dùng công cụ hoặc tương tác |
| `1 2 3 4` hoặc lăn chuột | Cuốc - Bình tưới - Hạt giống - Thu hoạch |
| `Tab` hoặc `Q` | Đổi loại hạt giống đang cầm |
| `I` | Mở **túi đồ**: chọn hạt giống để trồng, xem nông sản bán được và kiện rơm (chỉ hiện món đang có) |
| `J` | Bảng nhiệm vụ (dân làng + đơn giao hàng đã nhận) |
| `F` | Ăn nông sản để hồi thể lực |
| `F5` | Lưu game |
| `H` | Bật/tắt bảng hướng dẫn |

## Lưu / tải game

- **Tự động lưu** mỗi khi sang ngày mới (đi ngủ hoặc ngất lúc 02:00) và khi đóng cửa sổ; bấm **`F5`** để lưu ngay.
- Lần sau mở game, màn hình đầu hiện **`[E] Tiếp tục ván đã lưu`** hoặc **`[N] Chơi mới`** (bản lưu cũ được sao lưu thành `save.bak.properties`).
- File lưu là văn bản thường, đặt tại `~/.autumnfarm/save.properties` (Windows: `C:\Users\<tên>\.autumnfarm\`). Xoá file này là chơi lại từ đầu.
- Được lưu: ngày giờ, thời tiết, vàng, hạt giống, nông sản, thức ăn, cấp/XP, vị trí và thể lực, công cụ đang cầm, khu đã mở khoá, từng ô đất (đã cuốc, đã tưới, loại cây, số ngày lớn), vật nuôi (đã ăn / có sản phẩm), lượng thức ăn trong từng máng, cần câu / mồi, bảng giao hàng (đơn, uy tín, ngày bị cấm) và nhiệm vụ của dân làng.

## Cách chơi

1. **Cuốc đất** (`1`) trong ruộng -> **gieo hạt** (`3`) -> **tưới nước** (`2`) mỗi ngày -> **thu hoạch** (`4`) khi cây chín. Bình tưới dùng được trên mọi ô đã cuốc (kể cả chưa gieo); ô đã tưới thì giữ ướt khi gieo hạt.
2. Vào **cửa hàng của Lyra** (đứng trước quầy, bấm `E`): mua hạt giống, bán nông sản, **mở khoá khu mới**, mua vật nuôi và thức ăn.
3. Bấm `E` ở cửa nhà để **đi ngủ** -> sang ngày mới (cây lớn thêm, thể lực hồi đầy). Quá **02:00** bạn sẽ ngất và tự về nhà (chỉ hồi 60% thể lực).
4. Dân làng có dấu **"!"** trên đầu sẽ giao **nhiệm vụ giao hàng** (thưởng vàng + XP).
5. Mưa (ngẫu nhiên mỗi sáng) tưới sẵn toàn bộ ô đất; ô vừa cuốc hoặc vừa thu hoạch trong ngày mưa cũng ướt luôn.
6. **Máng ăn:** mỗi chuồng có 1 máng gỗ chứa tối đa **12 phần**. Bấm `E` cạnh máng để đổ thức ăn (**5 phần mỗi lần bấm**); hình máng đổi theo độ đầy (5 mức). Vật nuôi đói tự đi tới máng ăn (1 phần / con / ngày); vẫn có thể cho ăn tay.
7. **Câu cá:** mua cần câu (tre → sắt → vàng) và mồi ở sạp câu cá cạnh hồ; câu tối đa vài lần mỗi ngày, cá quý bán giá cao.
8. **Bảng giao hàng** (cạnh cửa hàng, mở khoá ở **cấp 5**): nhận đơn hàng trộn nhiều loại, thưởng cao hơn dân làng nhưng hạn gắt. Đơn nhận rồi nằm trong bảng nhiệm vụ (`J`); quá hạn bị trừ **uy tín** (dưới 70% ít đơn hơn, dưới 50% bị cấm nhận đơn 1-3 ngày), giao đơn được cộng uy tín, mỗi ngày tự hồi 5%.

### Khu vực mở khoá bằng vàng ở cửa hàng
| Khu | Giá | Cấp | Ghi chú |
|---|---|---|---|
| Ruộng nhỏ | miễn phí | 1 | khu đầu tiên (24 ô) |
| Ruộng lớn | 250 | 2 | thêm 24 ô |
| Chuồng gà | 200 | 2 | tặng sẵn 1 gà con |
| Vườn cây ăn quả | 450 | 3 | trồng táo, cam (12 chỗ) - cây cho quả nhiều lần |
| Bãi chăn cừu | 700 | 4 | len |
| Chuồng bò | 1000 | 5 | sữa |

Cây trồng mở khoá theo cấp: Lúa mì (1) - Cà rốt (2) - Cà chua (3) - Táo (3) - Bí ngô (5) - Cam (6). Cấp tối đa: **25**.

Vật nuôi cần được **ăn mỗi ngày** (tự ăn ở máng hoặc cho ăn tay bằng `E`); sáng hôm sau chúng có sản phẩm (biểu tượng nổi trên đầu) để thu.

## Ảnh chụp màn hình

| | |
|---|---|
| ![](docs/khoi-dau.png) | ![](docs/trong-trot.png) |
| ![](docs/vuon-cay.png) | ![](docs/chuong-bo.png) |
| ![](docs/cua-hang.png) | ![](docs/npc.png) |
| ![](docs/ban-dem.png) | ![](docs/troi-mua.png) |

## Kiến trúc (OOP)

```
farm
├─ Main                     điểm vào, tạo JFrame
├─ core     Game (JPanel, vòng lặp, vẽ)  Actions (cuốc/tưới/gieo/thu hoạch)  SaveGame (lưu/tải)
│           Input  AutoPilot (điều khiển bằng chuột)  Camera  DayNight (đồng hồ + ánh sáng ngày/đêm)
│           Fishing (mini-game câu cá)  DeliveryAnim (xe giao hàng)
│           Const  Direction  Weather   Interactable «interface»
├─ audio    Sfx (hiệu ứng ngắn, phát song song)  Bgm (nhạc nền lặp liền mạch)
│           SoundService (tiếng vật nuôi theo khoảng cách, bước chân)
│           WavFile (đọc + chuẩn hoá .wav trong sound/, cache)
├─ world    World (bản đồ, va chạm, vẽ nền)  Zone (khu có hàng rào, khoá/mở)
│           Plot (ô đất/cây, sinh trưởng)  Trough (máng ăn)  Prop (vật thể tĩnh)  LockSign  TileType
│           FishingSpot (cầu câu, sạp cần câu)  DeliverySpot (sạp giao hàng)
├─ entity   Entity «abstract» ─┬─ Player
│                              ├─ Npc ── Shopkeeper
│                              └─ Animal (Kind: gà / cừu / bò)
├─ item     Inventory  LevelSystem  Quest  CropType  Product  Tool  Rod   (enum + dữ liệu)
│           DeliveryBoard  DeliveryOrder (bảng đơn hàng, uy tín)
├─ gfx      Sprites  WorldSprites  Terrain  FishingSprites  DeliverySprites  TroughSprites (vẽ pixel-art bằng code)
│           Look  Particles  Light  Drawable «interface»  SimpleDrawable
└─ ui       Ui (tiện ích vẽ)  Hud  DialogueBox  ShopUi  InventoryUi  DeliveryUi
```

Các khái niệm OOP được dùng:

- **Kế thừa**: `Player`, `Npc`, `Animal` kế thừa `Entity` (vị trí, va chạm, bóng đổ); `Shopkeeper` kế thừa `Npc` và ghi đè `interact()` / `wantsBubble()`.
- **Đa hình qua interface**: `Interactable` (NPC, vật nuôi, cửa nhà, biển khoá đều bấm `E` được - `Game` chỉ gọi `interact()`); `Drawable` (mọi vật thể được sắp theo chiều sâu `sortY()` rồi vẽ đúng thứ tự - nhân vật đi vòng sau cây, sau quầy hàng...).
- **Đóng gói**: `Plot` tự quản lý sinh trưởng (`nextDay`, `stage`, `harvest`); `LevelSystem` giữ XP/cấp; `Inventory` giữ vàng, hạt, nông sản.
- **Enum có dữ liệu**: `CropType`, `Product`, `Animal.Kind`, `Tool`, `Zone.Id` mô tả cây/sản phẩm/vật nuôi - thêm loại mới chỉ cần thêm 1 dòng.
- **Thành phần (composition)**: `Game` ghép `World`, `Player`, `Inventory`, `LevelSystem`, `DayNight`, `Hud`, `ShopUi`, `Particles`...
- **Lớp tiện ích tĩnh + cache**: `Sprites`, `WorldSprites` sinh sprite theo yêu cầu và lưu cache.
- **Tách gói theo chức năng**: toàn bộ âm thanh nằm trong gói `farm.audio` (`Sfx` hiệu ứng ngắn, `Bgm` nhạc nền, `WavFile` đọc file) - nơi khác chỉ gọi `Sfx.coin()`, `Bgm.start("...")`, không cần biết chi tiết JavaSound.
