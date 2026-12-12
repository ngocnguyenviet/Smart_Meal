package vn.smartmeal.app;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Recipes {
    private static final Map<String, Recipe> BY_MEAL_ID = createRecipes();

    private Recipes() {
    }

    static Recipe forMeal(MealPlanner.Meal meal) {
        return meal == null ? null : BY_MEAL_ID.get(meal.id);
    }

    private static Map<String, Recipe> createRecipes() {
        Map<String, Recipe> recipes = new HashMap<>();

        recipes.put("rice-tofu-tomato", recipe(20, items(
                grams("Gạo", 60), grams("Đậu hũ", 150), grams("Cà chua", 120),
                grams("Rau cải", 100), grams("Hành lá", 5), ml("Dầu ăn", 7), ml("Nước tương", 8)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Cắt đậu hũ thành miếng vừa ăn, băm cà chua và hành lá.",
                "Áp chảo đậu hũ với dầu đến khi vàng nhẹ. Thêm cà chua, nước tương và 2 thìa canh nước, đun 5 phút cho sốt sánh.",
                "Luộc rau cải 2–3 phút. Rắc hành lá lên đậu hũ rồi ăn cùng cơm và rau."));

        recipes.put("rice-omelet", recipe(15, items(
                grams("Gạo", 60), count("Trứng gà", 2, "quả"), grams("Hành lá", 8),
                grams("Dưa leo", 60), grams("Rau cải", 80), ml("Dầu ăn", 7), ml("Nước mắm", 5)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Thái dưa leo, luộc rau cải 2–3 phút rồi để ráo.",
                "Đánh đều trứng với hành lá thái nhỏ và nước mắm. Rót vào chảo đã làm nóng với dầu.",
                "Để lửa vừa, lật trứng khi mặt dưới vàng. Chiên đến khi trứng chín rồi dùng với cơm, dưa leo và rau cải."));

        recipes.put("rice-ginger-chicken", recipe(30, items(
                grams("Gạo", 60), grams("Thịt gà", 140), grams("Gừng", 12), grams("Rau cải", 100),
                ml("Nước mắm", 10), ml("Dầu ăn", 7), grams("Đường", 4)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Thái gà thành miếng nhỏ, ướp với gừng thái sợi, nước mắm và đường khoảng 5 phút.",
                "Đảo gà với dầu đến khi săn. Thêm 60 ml nước và đun nhỏ lửa 12–15 phút đến khi gà chín và sốt sánh lại.",
                "Luộc rau cải 2–3 phút rồi dọn gà kho và rau với cơm."));

        recipes.put("pork-rice-noodle-soup", recipe(25, items(
                grams("Bún tươi", 180), grams("Thịt heo bằm", 100), grams("Cà chua", 120),
                grams("Hành lá", 6), grams("Xà lách", 50), ml("Dầu ăn", 5), ml("Nước mắm", 8)),
                "Rửa xà lách và hành lá. Cắt cà chua thành múi và chần nhanh bún qua nước sôi.",
                "Xào thịt bằm với dầu cho tơi, thêm cà chua và đảo 2 phút. Rót 350 ml nước, nêm nước mắm rồi đun liu riu 8 phút.",
                "Cho bún vào tô, chan nước dùng và thịt đã chín. Rắc hành lá, ăn cùng xà lách."));

        recipes.put("rice-turmeric-fish", recipe(30, items(
                grams("Gạo", 60), grams("Cá rô phi phi lê", 150), grams("Nghệ tươi", 8),
                grams("Rau cải", 100), ml("Nước mắm", 10), grams("Đường", 4), ml("Dầu ăn", 7)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Cắt cá thành miếng, ướp 5 phút với nghệ giã, nước mắm và đường.",
                "Áp chảo cá với dầu cho săn mặt. Thêm 70 ml nước rồi kho lửa nhỏ 12–15 phút, đến khi cá chín và dễ tách thớ.",
                "Luộc rau cải 2–3 phút rồi dùng với cá kho và cơm."));

        recipes.put("chicken-glass-noodles", recipe(25, items(
                grams("Miến dong khô", 65), grams("Thịt gà", 130), grams("Nấm hương khô", 8),
                grams("Cà rốt", 50), grams("Hành lá", 5), ml("Nước mắm", 8)),
                "Ngâm riêng miến và nấm trong nước ấm khoảng 10 phút. Rửa nấm, bỏ chân cứng rồi thái lát.",
                "Đun 400 ml nước với gà thái mỏng, nấm và cà rốt thái sợi. Hớt bọt rồi nấu đến khi gà chín và cà rốt mềm.",
                "Thêm nước mắm và cho miến vào nồi khoảng 2–3 phút. Múc ra tô rồi rắc hành lá."));

        recipes.put("rice-pumpkin-shrimp", recipe(25, items(
                grams("Gạo", 65), grams("Tôm bóc vỏ", 100), grams("Bí đỏ", 160),
                grams("Hành lá", 5), grams("Rau mùi", 4), ml("Nước mắm", 7), ml("Dầu ăn", 3)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Bỏ chỉ tôm, băm tôm và cắt bí đỏ thành miếng nhỏ.",
                "Đảo tôm với dầu cho săn. Đổ 350 ml nước, thêm bí đỏ và đun đến khi bí mềm và tôm chín.",
                "Nêm nước mắm. Tắt bếp, rắc hành lá và rau mùi rồi ăn canh cùng cơm."));

        recipes.put("rice-beef-greens", recipe(20, items(
                grams("Gạo", 60), grams("Thịt bò", 140), grams("Rau cải", 130),
                grams("Tỏi", 6), ml("Dầu ăn", 10), ml("Nước tương", 10)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Thái bò mỏng ngang thớ, cắt rau cải và băm tỏi.",
                "Làm nóng nửa phần dầu, phi một nửa tỏi rồi xào bò với một nửa nước tương. Trút bò ra đĩa khi vừa chín tới.",
                "Dùng số dầu, tỏi và nước tương còn lại để xào rau. Cho bò trở lại chảo, đảo đều rồi dọn với cơm."));

        recipes.put("mushroom-tofu-noodles", recipe(20, items(
                grams("Bún tươi", 180), grams("Đậu hũ", 140), grams("Nấm bào ngư", 90),
                grams("Giá đỗ", 50), grams("Hành lá", 6), ml("Nước tương", 10), ml("Dầu ăn", 6)),
                "Xé nấm thành sợi to, cắt đậu hũ thành miếng. Chần bún và giá riêng rồi để ráo.",
                "Xào nấm với dầu 2–3 phút. Thêm 350 ml nước, đậu hũ và nước tương, đun sôi nhẹ 5 phút.",
                "Cho bún và giá vào tô, chan nước dùng cùng đậu hũ và nấm. Rắc hành lá."));

        recipes.put("egg-tomato-rice-soup", recipe(15, items(
                grams("Gạo", 55), count("Trứng gà", 2, "quả"), grams("Cà chua", 120),
                grams("Rau cải", 80), grams("Hành lá", 5), ml("Nước mắm", 7), ml("Dầu ăn", 4)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Cắt cà chua thành múi, cắt rau cải và đánh tan trứng.",
                "Đảo cà chua với dầu đến khi mềm nhẹ. Thêm 300 ml nước, nước mắm và rau cải, đun sôi 2 phút.",
                "Rót trứng từ từ để tạo vân, nấu thêm đến khi trứng chín hẳn. Rắc hành lá và ăn cùng cơm."));

        recipes.put("sardine-rice", recipe(15, items(
                grams("Gạo", 60), grams("Cá mòi hộp", 90), grams("Cà chua", 100),
                grams("Dưa leo", 80), grams("Hành tím", 10), ml("Dầu ăn", 4)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Băm hành tím, thái cà chua và cắt lát dưa leo.",
                "Phi hành với dầu, thêm cà chua và 2 thìa canh nước. Nấu khoảng 5 phút đến khi cà chua mềm.",
                "Thêm cá mòi và phần sốt trong hộp. Đun nhỏ lửa cho nóng đều rồi ăn cùng cơm và dưa leo."));

        recipes.put("chicken-cabbage-rice", recipe(20, items(
                grams("Gạo", 60), grams("Thịt gà", 140), grams("Bắp cải", 110), grams("Cà rốt", 50),
                grams("Tỏi", 6), ml("Nước tương", 10), ml("Dầu ăn", 7)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Thái gà và bắp cải vừa ăn, thái sợi cà rốt rồi băm tỏi.",
                "Phi tỏi với dầu, cho gà vào xào 5–6 phút. Thêm cà rốt và bắp cải, xào tiếp đến khi gà chín và rau vừa mềm.",
                "Nêm nước tương, đảo thêm khoảng 1 phút rồi dọn với cơm."));

        recipes.put("pork-green-bean-rice", recipe(20, items(
                grams("Gạo", 60), grams("Thịt heo bằm", 110), grams("Đậu que", 130),
                grams("Tỏi", 6), ml("Nước mắm", 7), ml("Dầu ăn", 6)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Tước xơ đậu que, cắt khúc rồi chần 2 phút.",
                "Phi tỏi trong dầu. Xào thịt bằm đến khi chín tơi rồi thêm đậu que và nước mắm.",
                "Đảo thêm 2–3 phút cho đậu vừa mềm, rưới một ít nước nếu chảo khô. Dùng với cơm."));

        recipes.put("tofu-sandwich", recipe(10, items(
                count("Bánh mì", 1, "ổ"), grams("Đậu hũ", 130), grams("Dưa leo", 45),
                grams("Rau mùi", 4), grams("Cà rốt", 35), ml("Dầu ăn", 5), ml("Nước tương", 6)),
                "Thấm khô đậu hũ rồi thái lát. Áp chảo với dầu 2–3 phút mỗi mặt, rưới một nửa nước tương.",
                "Rửa rau, thái dưa leo và bào sợi cà rốt. Xẻ dọc ổ bánh mì và làm nóng nếu thích.",
                "Kẹp đậu hũ, dưa leo, cà rốt và rau mùi. Rưới phần nước tương còn lại."));

        recipes.put("tuna-sandwich", recipe(10, items(
                count("Bánh mì", 1, "ổ"), grams("Cá ngừ hộp", 90), grams("Dưa leo", 55),
                grams("Xà lách", 30), grams("Sốt mayonnaise", 15)),
                "Để ráo cá ngừ, tán cá thành miếng nhỏ rồi trộn với mayonnaise.",
                "Rửa xà lách, để ráo và thái mỏng dưa leo. Xẻ dọc ổ bánh mì.",
                "Lót xà lách, thêm hỗn hợp cá ngừ và dưa leo rồi kẹp bánh mì lại."));

        recipes.put("rice-shrimp-water-spinach", recipe(20, items(
                grams("Gạo", 65), grams("Tôm bóc vỏ", 130), grams("Rau muống", 120),
                grams("Tỏi", 8), ml("Nước mắm", 10), grams("Đường", 5), ml("Dầu ăn", 8)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Bỏ chỉ tôm, nhặt và rửa rau muống, băm tỏi.",
                "Phi nửa phần tỏi với nửa phần dầu, cho tôm, nước mắm, đường và 30 ml nước vào. Rim 4–6 phút đến khi tôm chín và nước sánh nhẹ.",
                "Xào rau muống với số tỏi và dầu còn lại khoảng 3–4 phút. Dọn tôm rim và rau với cơm."));

        recipes.put("rice-tofu-mushroom", recipe(15, items(
                grams("Gạo", 60), grams("Đậu hũ", 150), grams("Nấm đùi gà", 90),
                grams("Cà rốt", 45), grams("Tỏi", 6), ml("Nước tương", 9), ml("Dầu ăn", 7)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Cắt đậu hũ thành miếng, thái nấm và cà rốt thành lát mỏng.",
                "Áp chảo đậu hũ với một nửa dầu đến khi vàng nhẹ, rồi gắp ra đĩa.",
                "Phi tỏi với dầu còn lại, xào nấm và cà rốt 4 phút. Cho đậu hũ trở lại, nêm nước tương và dọn với cơm."));

        recipes.put("vermicelli-egg", recipe(15, items(
                grams("Bún tươi", 170), count("Trứng gà", 2, "quả"), grams("Dưa leo", 60),
                grams("Xà lách", 50), ml("Nước mắm", 10), ml("Nước cốt chanh", 10), grams("Đường", 5)),
                "Luộc trứng đến khi lòng đỏ chín. Ngâm trứng trong nước mát, bóc vỏ và cắt đôi.",
                "Chần nhanh bún rồi để ráo. Rửa xà lách và thái dưa leo thành sợi.",
                "Hòa nước mắm, nước cốt chanh và đường với 30 ml nước. Trộn với bún và rau rồi xếp trứng lên trên."));

        recipes.put("broken-rice-pork", recipe(35, items(
                grams("Gạo tấm", 75), grams("Sườn heo", 170), grams("Hành lá", 8),
                grams("Dưa leo", 60), grams("Đồ chua", 40), grams("Tỏi", 6), ml("Nước mắm", 14),
                ml("Dầu ăn", 8), grams("Đường", 8)),
                "Vo gạo tấm và nấu theo hướng dẫn trên gói. Ướp sườn với tỏi băm, một nửa nước mắm và đường trong 10 phút.",
                "Áp chảo sườn với một nửa dầu, trở mặt cho vàng đều rồi đậy nắp để sườn chín hẳn. Làm nóng phần dầu còn lại và rưới lên hành thái nhỏ.",
                "Hòa phần nước mắm còn lại với 20 ml nước. Dọn sườn với cơm tấm, mỡ hành, dưa leo và đồ chua."));

        recipes.put("beef-pho", recipe(30, items(
                grams("Bánh phở tươi", 200), grams("Thịt bò", 120), ml("Nước dùng bò", 420),
                grams("Hành tây", 45), grams("Gừng", 12), grams("Hoa hồi", 2),
                grams("Hành lá", 6), grams("Rau thơm", 20), ml("Nước mắm", 6)),
                "Áp chảo hành tây và gừng tới khi dậy mùi. Đun cùng nước dùng bò và hoa hồi 15 phút rồi gắp hoa hồi ra.",
                "Thái bò mỏng ngang thớ, cho vào nước dùng đang sôi đến khi chín. Nêm nước mắm và chần bánh phở riêng.",
                "Xếp bánh phở, thịt bò và hành lá vào tô. Chan nước dùng nóng và dùng cùng rau thơm."));

        recipes.put("grilled-pork-noodles", recipe(30, items(
                grams("Bún tươi", 185), grams("Thịt nạc vai heo", 130), grams("Xà lách", 55),
                grams("Dưa leo", 55), grams("Đậu phộng rang", 10), grams("Sả", 15), grams("Tỏi", 6),
                ml("Nước mắm", 15), ml("Nước cốt chanh", 8), grams("Đường", 8), ml("Dầu ăn", 5)),
                "Thái thịt mỏng, ướp 10 phút với sả, tỏi băm, một nửa nước mắm và một nửa đường.",
                "Áp chảo thịt với dầu, lật cho xém đều và thịt chín hẳn. Chần bún, rửa rau và thái dưa leo.",
                "Hòa phần nước mắm, đường còn lại với nước cốt chanh và 30 ml nước. Xếp bún, rau và thịt vào tô, thêm đậu phộng rồi chan nước mắm."));

        recipes.put("egg-sandwich", recipe(12, items(
                count("Bánh mì", 1, "ổ"), count("Trứng gà", 2, "quả"), grams("Dưa leo", 45),
                grams("Đồ chua", 35), grams("Rau mùi", 4), ml("Dầu ăn", 5), ml("Nước tương", 5)),
                "Rửa rau mùi, thái lát dưa leo và vắt nhẹ đồ chua cho ráo. Xẻ và làm nóng ổ bánh mì.",
                "Đập trứng vào chảo có dầu nóng. Hạ lửa, đậy nắp và chiên đến khi trứng chín.",
                "Kẹp trứng vào bánh mì với dưa leo, đồ chua và rau mùi rồi rưới nước tương."));

        recipes.put("chicken-rice-shop", recipe(45, items(
                grams("Gạo", 75), grams("Đùi gà nguyên da", 220), grams("Dưa leo", 70),
                grams("Gừng", 12), grams("Tỏi", 6), ml("Dầu ăn", 20), ml("Nước mắm", 12),
                ml("Nước cốt chanh", 10), grams("Đường", 6)),
                "Luộc đùi gà với gừng ở lửa nhỏ đến khi gà chín hẳn. Lấy một phần nước luộc gà để nấu gạo thành cơm.",
                "Thấm khô đùi gà. Áp chảo với dầu trên lửa vừa, mặt da úp xuống trước, rồi lật cho vàng đều.",
                "Pha nước mắm với tỏi, chanh, đường và 25 ml nước. Dùng gà với cơm, dưa leo thái lát và nước chấm."));

        recipes.put("crab-noodle-soup", recipe(35, items(
                grams("Bún tươi", 180), grams("Cua đồng xay", 180), grams("Đậu hũ", 80),
                grams("Cà chua", 130), grams("Hành tím", 10), grams("Hành lá", 6),
                grams("Rau thơm", 25), ml("Nước mắm", 10), ml("Dầu ăn", 7)),
                "Khuấy cua đồng xay với 450 ml nước rồi lọc qua rây mịn, bỏ bã. Đun lửa vừa cho riêu nổi lên rồi vớt ra để riêng.",
                "Phi hành tím với dầu, xào cà chua rồi cho vào nồi nước cua. Thêm đậu hũ cắt miếng, nước mắm và đun sôi nhẹ 5 phút.",
                "Chần bún rồi xếp vào tô cùng riêu cua và đậu hũ. Chan nước dùng, thêm hành lá và rau thơm."));

        recipes.put("vegetarian-rice-shop", recipe(25, items(
                grams("Gạo", 65), grams("Đậu hũ", 150), grams("Nấm bào ngư", 90),
                grams("Rau cải", 80), grams("Cà rốt", 60), ml("Nước tương", 12), ml("Dầu ăn", 9)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Cắt đậu hũ, xé nấm và thái rau cải với cà rốt.",
                "Dùng một nửa dầu để áp chảo đậu hũ vàng đều. Hòa nước tương với 40 ml nước, thêm vào chảo và rim 3 phút.",
                "Dùng dầu còn lại xào nấm, cà rốt và rau cải đến khi vừa chín. Dọn rau và đậu hũ với cơm."));

        recipes.put("chicken-pho", recipe(30, items(
                grams("Bánh phở tươi", 200), grams("Thịt gà", 130), ml("Nước dùng gà", 420),
                grams("Gừng", 12), grams("Hành tây", 45), grams("Hành lá", 6),
                grams("Rau thơm", 20), ml("Nước mắm", 7)),
                "Áp chảo gừng và hành tây tới khi thơm. Cho vào nước dùng cùng thịt gà và đun nhỏ lửa đến khi gà chín.",
                "Vớt gà, để nguội bớt rồi thái lát hoặc xé sợi. Nêm nước dùng với nước mắm, chần bánh phở riêng.",
                "Cho bánh phở, gà và hành lá vào tô, chan nước dùng nóng rồi dùng cùng rau thơm."));

        recipes.put("fish-noodle-soup", recipe(25, items(
                grams("Bún tươi", 180), grams("Cá rô phi phi lê", 145), grams("Cà chua", 130),
                grams("Thì là", 10), grams("Rau cải", 75), grams("Hành tím", 8),
                ml("Nước mắm", 10), ml("Dầu ăn", 7)),
                "Cắt cá thành miếng, thái cà chua thành múi. Phi hành tím với dầu rồi xào cà chua đến khi hơi mềm.",
                "Thêm 400 ml nước và nước mắm. Khi sôi, cho cá và rau cải vào, nấu lửa vừa đến khi cá chín và rau mềm.",
                "Chần bún rồi cho vào tô. Xếp cá, rau cải và thì là thái nhỏ lên trên, sau đó chan nước dùng."));

        recipes.put("shrimp-pork-rolls", recipe(30, items(
                count("Bánh tráng cuốn", 3, "lá"), grams("Bún tươi", 95), grams("Tôm bóc vỏ", 65),
                grams("Thịt nạc vai heo", 65), grams("Xà lách", 55), grams("Rau thơm", 20),
                grams("Tương đen", 20), grams("Đậu phộng rang", 8)),
                "Luộc thịt đến khi chín hẳn rồi thái miếng mỏng. Luộc tôm, bổ đôi theo chiều dọc. Rửa và để ráo rau.",
                "Làm ẩm từng lá bánh tráng. Xếp xà lách, rau thơm, bún và thịt ở mép dưới, gập hai bên rồi đặt tôm và cuộn chắc tay.",
                "Pha tương đen với 1 thìa canh nước ấm, rắc đậu phộng giã nhỏ rồi dùng để chấm."));

        recipes.put("chicken-sticky-rice", recipe(40, items(
                grams("Gạo nếp", 80), grams("Thịt gà", 120), grams("Hành tím", 18),
                grams("Hành lá", 6), ml("Nước mắm", 7), ml("Dầu ăn", 8)),
                "Vo gạo nếp rồi ngâm khoảng 2 giờ trước khi nấu. Để ráo và hấp 25–30 phút đến khi hạt nếp mềm.",
                "Trong lúc hấp, luộc gà riêng đến khi chín, xé sợi và trộn với nước mắm.",
                "Phi hành tím với dầu đến vàng rồi vớt ra. Rưới dầu hành còn nóng lên hành lá, sau đó dọn xôi với gà và hai loại hành."));

        recipes.put("nam-vang-noodles", recipe(35, items(
                grams("Hủ tiếu khô", 75), grams("Thịt heo bằm", 80), grams("Tôm bóc vỏ", 70),
                count("Trứng cút", 3, "quả"), grams("Giá đỗ", 50), grams("Hẹ", 12),
                grams("Hành tím", 8), ml("Nước dùng heo", 420), ml("Dầu ăn", 5), ml("Nước mắm", 8)),
                "Ngâm rồi luộc hủ tiếu theo hướng dẫn trên gói. Luộc chín trứng cút, bóc vỏ và rửa sạch giá, hẹ.",
                "Phi hành tím với dầu, xào thịt bằm cho tơi. Đun nước dùng, cho tôm vào nấu chín rồi nêm nước mắm.",
                "Cho hủ tiếu vào tô với thịt bằm, tôm, trứng, giá đã chần và hẹ cắt khúc. Chan nước dùng nóng."));

        recipes.put("turmeric-noodles", recipe(35, items(
                grams("Sợi mì Quảng tươi", 190), grams("Thịt gà", 140), grams("Nghệ tươi", 8),
                grams("Tỏi", 6), grams("Đậu phộng rang", 10), grams("Rau thơm", 30),
                count("Bánh tráng nướng", 1, "miếng"), ml("Dầu ăn", 7), ml("Nước mắm", 10)),
                "Ướp gà thái miếng với nghệ giã, tỏi băm và nước mắm 10 phút. Chần sợi mì qua nước sôi rồi để ráo.",
                "Xào gà với dầu đến khi săn, thêm 180 ml nước, đậy nắp và đun nhỏ lửa 12–15 phút đến khi gà chín.",
                "Xếp mì và gà vào tô, chan một ít nước kho. Thêm đậu phộng, rau thơm và bánh tráng nướng bẻ miếng."));

        recipes.put("braised-fish-rice-shop", recipe(35, items(
                grams("Gạo", 65), grams("Cá basa phi lê", 155), grams("Rau ngót", 100),
                grams("Hành tím", 9), grams("Tiêu xay", 2), ml("Nước mắm", 14),
                ml("Dầu ăn", 5), grams("Đường", 5)),
                "Chuẩn bị cơm đã nấu từ phần gạo. Ướp cá cắt miếng với hành tím băm, tiêu, đường và hai phần ba nước mắm.",
                "Áp chảo cá với dầu đến khi săn. Thêm 80 ml nước và kho nhỏ lửa khoảng 15 phút đến khi cá chín và nước kho sánh lại.",
                "Vò nhẹ rau ngót, nấu với 300 ml nước đến khi rau mềm rồi nêm nước mắm còn lại. Dùng canh và cá kho với cơm."));

        recipes.put("grilled-pork-sandwich", recipe(25, items(
                count("Bánh mì", 1, "ổ"), grams("Thịt nạc vai heo", 130), grams("Dưa leo", 45),
                grams("Đồ chua", 35), grams("Rau mùi", 5), grams("Sả", 12), grams("Tỏi", 5),
                ml("Nước mắm", 8), grams("Đường", 5), ml("Dầu ăn", 5), grams("Sốt mayonnaise", 10)),
                "Thái thịt mỏng, ướp với sả, tỏi băm, nước mắm và đường khoảng 8 phút.",
                "Áp chảo thịt với dầu trên lửa vừa, trở mặt đến khi thịt xém đều và chín hẳn. Rửa rau mùi và thái lát dưa leo.",
                "Xẻ bánh mì, phết mayonnaise rồi kẹp thịt với dưa leo, đồ chua và rau mùi."));

        return Collections.unmodifiableMap(recipes);
    }

    private static List<Ingredient> items(Ingredient... ingredients) {
        return Collections.unmodifiableList(Arrays.asList(ingredients));
    }

    private static Ingredient grams(String name, int amount) {
        return count(name, amount, "g");
    }

    private static Ingredient ml(String name, int amount) {
        return count(name, amount, "ml");
    }

    private static Ingredient count(String name, int amount, String unit) {
        return new Ingredient(name, amount, unit);
    }

    private static Recipe recipe(int minutes, List<Ingredient> ingredients, String... steps) {
        return new Recipe(minutes, ingredients, Collections.unmodifiableList(Arrays.asList(steps)));
    }

    static final class Recipe {
        private static final Pattern WATER = Pattern.compile("([0-9]+)(?= (?:ml|thìa canh) nước)");
        final int minutes;
        final List<Ingredient> ingredients;
        final List<String> steps;

        // Water is mentioned only in the instructions, not in the grocery list.
        String step(int index, int portions) {
            String instruction = steps.get(index);
            if (portions == 1) {
                return instruction;
            }
            Matcher water = WATER.matcher(instruction);
            StringBuffer scaled = new StringBuffer();
            while (water.find()) {
                water.appendReplacement(scaled, String.valueOf(Integer.parseInt(water.group(1)) * portions));
            }
            return water.appendTail(scaled).toString();
        }

        private Recipe(int minutes, List<Ingredient> ingredients, List<String> steps) {
            this.minutes = minutes;
            this.ingredients = ingredients;
            this.steps = steps;
        }
    }

    static final class Ingredient {
        final String name;
        final int amount;
        final String unit;

        Ingredient(String name, int amount, String unit) {
            this.name = name;
            this.amount = amount;
            this.unit = unit;
        }
    }
}
