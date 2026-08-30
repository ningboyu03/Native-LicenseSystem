package com.license;

import com.license.core.CardType;
import com.license.core.LicenseGenerator;

/**
 * 卡密生成器核心逻辑自测
 */
public class SelfTest {

    public static void main(String[] args) {
        String secretKey = "MySecretKey2024!@#";
        String deviceCode = "123456";

        LicenseGenerator gen = new LicenseGenerator(secretKey);

        System.out.println("========== 卡密生成器自测 ==========");
        System.out.println("密钥: " + secretKey);
        System.out.println("设备码: " + deviceCode);
        System.out.println();

        int pass = 0;
        int fail = 0;

        // 测试所有卡类型
        for (CardType type : CardType.values()) {
            String license = gen.generate(type, deviceCode);
            boolean valid = gen.validate(license);
            CardType parsedType = gen.parseCardType(license);
            String parsedDevice = gen.parseDeviceCode(license);

            boolean ok = valid
                    && parsedType == type
                    && parsedDevice.equals(deviceCode)
                    && license.length() == LicenseGenerator.LICENSE_LENGTH
                    && license.matches("\\d{10}");

            System.out.printf("[%s] %-12s -> %s  (解析:%s/%s, 时长:%s)%n",
                    ok ? "PASS" : "FAIL",
                    type.getName(),
                    license,
                    parsedType.getName(),
                    parsedDevice,
                    type.getDurationText());

            if (ok) pass++; else fail++;
        }

        System.out.println();

        // 测试错误密钥验证
        LicenseGenerator wrongGen = new LicenseGenerator("WrongKey");
        String testLicense = gen.generate(CardType.MONTH_CARD, deviceCode);
        boolean wrongValid = wrongGen.validate(testLicense);
        System.out.printf("[%s] 错误密钥验证应为 false: 实际=%s%n",
                !wrongValid ? "PASS" : "FAIL", wrongValid);
        if (!wrongValid) pass++; else fail++;

        // 测试篡改卡密
        char[] tampered = testLicense.toCharArray();
        tampered[9] = (tampered[9] == '0') ? '1' : '0';
        String tamperedLicense = new String(tampered);
        boolean tamperedValid = gen.validate(tamperedLicense);
        System.out.printf("[%s] 篡改卡密验证应为 false: 实际=%s%n",
                !tamperedValid ? "PASS" : "FAIL", tamperedValid);
        if (!tamperedValid) pass++; else fail++;

        // 测试过期时间计算
        long now = System.currentTimeMillis();
        long expire = gen.calculateExpireTime(testLicense, now);
        long expected = now + CardType.MONTH_CARD.getDurationMillis();
        boolean expireOk = expire == expected;
        System.out.printf("[%s] 月卡过期时间计算: 偏差=%dms%n",
                expireOk ? "PASS" : "FAIL", Math.abs(expire - expected));
        if (expireOk) pass++; else fail++;

        // 测试终身卡
        String lifeLicense = gen.generate(CardType.LIFETIME_CARD, deviceCode);
        long lifeExpire = gen.calculateExpireTime(lifeLicense, now);
        boolean lifeOk = lifeExpire == Long.MAX_VALUE;
        System.out.printf("[%s] 终身卡过期时间=Long.MAX_VALUE: %s%n",
                lifeOk ? "PASS" : "FAIL", lifeOk);
        if (lifeOk) pass++; else fail++;

        System.out.println();
        System.out.println("========== 测试结果: " + pass + " 通过, " + fail + " 失败 ==========");
        System.exit(fail > 0 ? 1 : 0);
    }
}
