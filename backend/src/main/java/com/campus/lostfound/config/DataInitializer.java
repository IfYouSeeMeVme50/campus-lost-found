package com.campus.lostfound.config;

import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.CampusVerification;
import com.campus.lostfound.entity.Category;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.Location;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.MatchResult;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.entity.VerificationQuestion;
import com.campus.lostfound.mapper.CampusVerificationMapper;
import com.campus.lostfound.mapper.CategoryMapper;
import com.campus.lostfound.mapper.FoundItemMapper;
import com.campus.lostfound.mapper.LocationMapper;
import com.campus.lostfound.mapper.LostItemMapper;
import com.campus.lostfound.mapper.UserMapper;
import com.campus.lostfound.mapper.VerificationQuestionMapper;
import com.campus.lostfound.service.ClaimService;
import com.campus.lostfound.service.MatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final CampusVerificationMapper verificationMapper;
    private final CategoryMapper categoryMapper;
    private final LocationMapper locationMapper;
    private final LostItemMapper lostItemMapper;
    private final FoundItemMapper foundItemMapper;
    private final VerificationQuestionMapper questionMapper;
    private final PasswordEncoder passwordEncoder;
    private final MatchService matchService;
    private final ClaimService claimService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userMapper.selectCount(null) > 0) {
            return;
        }
        log.info("初始化演示数据...");

        User admin = user("admin", "admin123", "系统管理员", "ADMIN");
        User student1 = user("20230001", "123456", "李同学", "STUDENT");
        User student2 = user("20230002", "123456", "王同学", "STUDENT");

        CampusVerification verification = new CampusVerification();
        verification.setUserId(student1.getId());
        verification.setStudentNo("20230001");
        verification.setRealName("李同学");
        verification.setCollege("计算机学院");
        verification.setStatus("APPROVED");
        verificationMapper.insert(verification);

        Category card = category("校园卡", "card", 1);
        Category cup = category("水杯", "cup", 2);
        Category earphone = category("耳机", "headset", 3);
        Category key = category("钥匙", "key", 4);
        Category bag = category("书包", "bag", 5);
        Category device = category("电子设备", "phone", 6);
        Category certificate = category("证件", "idcard", 7);
        category("其他", "more", 8);

        Location library = location("图书馆", "图书馆主楼", 39.9042, 116.4074);
        Location teaching1 = location("第一教学楼", "一教", 39.9055, 116.4090);
        Location canteen = location("第一食堂", "一食堂", 39.9030, 116.4050);
        Location gym = location("体育馆", "体育馆", 39.9070, 116.4100);
        Location dorm = location("宿舍 A 区", "A 区", 39.9010, 116.4030);
        location("第二教学楼", "二教", 39.9060, 116.4075);
        location("操场", "东操场", 39.9080, 116.4120);

        LocalDateTime now = LocalDateTime.now();

        LostItem lost1 = new LostItem();
        lost1.setUserId(student1.getId());
        lost1.setCategoryId(card.getId());
        lost1.setLocationId(library.getId());
        lost1.setTitle("校园卡丢失（李同学）");
        lost1.setDescription("黑色卡套校园卡，学号 20230001，姓名李同学，卡号尾号 1234，昨天在图书馆三楼自习后丢失。");
        lost1.setLostTime(now.minusHours(5));
        lost1.setStatus("OPEN");
        lost1.setContact("微信：li1234");
        lost1.setViewCount(0);
        lostItemMapper.insert(lost1);

        LostItem lost2 = new LostItem();
        lost2.setUserId(student1.getId());
        lost2.setCategoryId(device.getId());
        lost2.setLocationId(gym.getId());
        lost2.setTitle("白色无线耳机丢失");
        lost2.setDescription("白色蓝牙耳机，充电盒有划痕，体育馆看台丢失，耳机右耳有轻微磨损。");
        lost2.setLostTime(now.minusHours(30));
        lost2.setStatus("OPEN");
        lost2.setContact("微信：li1234");
        lost2.setViewCount(0);
        lostItemMapper.insert(lost2);

        FoundItem found1 = new FoundItem();
        found1.setUserId(student2.getId());
        found1.setCategoryId(card.getId());
        found1.setLocationId(library.getId());
        found1.setTitle("图书馆捡到校园卡");
        found1.setDescription("图书馆三楼捡到黑色卡套校园卡，姓名李同学，卡号尾号 1234，已交到图书馆服务台。");
        found1.setFoundTime(now.minusHours(3));
        found1.setStoragePlace("图书馆一楼服务台");
        found1.setStatus("OPEN");
        found1.setContact("请通过站内私信联系");
        found1.setViewCount(0);
        foundItemMapper.insert(found1);

        FoundItem found2 = new FoundItem();
        found2.setUserId(student2.getId());
        found2.setCategoryId(earphone.getId());
        found2.setLocationId(gym.getId());
        found2.setTitle("体育馆捡到白色耳机");
        found2.setDescription("体育馆看台捡到白色蓝牙耳机，充电盒有划痕，暂由体育馆前台保管。");
        found2.setFoundTime(now.minusHours(26));
        found2.setStoragePlace("体育馆前台");
        found2.setStatus("OPEN");
        found2.setContact("请通过站内私信联系");
        found2.setViewCount(0);
        foundItemMapper.insert(found2);

        VerificationQuestion question = new VerificationQuestion();
        question.setItemType("FOUND");
        question.setItemId(found1.getId());
        question.setQuestion("校园卡上的姓名是什么？");
        question.setAnswerHash(passwordEncoder.encode("李同学"));
        question.setMaxAttempts(3);
        questionMapper.insert(question);

        List<MatchResult> matches = matchService.runForLost(lost1.getId());
        matchService.runForLost(lost2.getId());
        matchService.runForFound(found1.getId());
        if (!matches.isEmpty()) {
            MatchResult best = matches.get(0);
            claimService.create(student1.getId(), new Dtos.ClaimReq(found1.getId(), lost1.getId(),
                    best.getId(), "这是我的校园卡，姓名李同学，卡号尾号 1234，可提供学号验证。", null));
        }

        log.info("演示数据初始化完成：admin/admin123，学生 20230001/123456、20230002/123456");
        log.debug("admin id={}, student1 id={}, student2 id={}", admin.getId(), student1.getId(), student2.getId());
        log.debug("categories: {} {} {} {} {} {} {} {}", card.getName(), cup.getName(), earphone.getName(),
                key.getName(), bag.getName(), device.getName(), certificate.getName(), "其他");
        log.debug("locations: {} {} {} {} {}", library.getName(), teaching1.getName(), canteen.getName(),
                gym.getName(), dorm.getName());
    }

    private User user(String username, String password, String nickname, String role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setRole(role);
        user.setStatus("ACTIVE");
        userMapper.insert(user);
        return user;
    }

    private Category category(String name, String icon, int sort) {
        Category category = new Category();
        category.setName(name);
        category.setParentId(0L);
        category.setIcon(icon);
        category.setSortOrder(sort);
        categoryMapper.insert(category);
        return category;
    }

    private Location location(String name, String building, double lat, double lng) {
        Location location = new Location();
        location.setName(name);
        location.setBuilding(building);
        location.setLatitude(lat);
        location.setLongitude(lng);
        location.setCampus("主校区");
        locationMapper.insert(location);
        return location;
    }
}
