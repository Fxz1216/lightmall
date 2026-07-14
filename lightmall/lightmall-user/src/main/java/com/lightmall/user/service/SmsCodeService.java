package com.lightmall.user.service;

/**
 * 短信验证码服务
 */
public interface SmsCodeService {

    /**
     * 发送验证码
     *
     * @param phone 手机号
     * @param scene 场景: REGISTER / LOGIN / RESET_PWD / BIND
     */
    void send(String phone, String scene);

    /**
     * 校验验证码(校验成功后自动删除)
     *
     * @param phone   手机号
     * @param scene   场景
     * @param smsCode 验证码
     * @return true=校验通过
     */
    boolean verify(String phone, String scene, String smsCode);
}
