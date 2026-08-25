package com.wl.hellollm;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.function.Function;

@Configuration
public class FunctionCallConfiguration {

    /**
     * 将已有的 Spring Service 方法包装成模型可以调用的工具。
     */
    @Bean
    @Description("根据用户输入的标准时区 ID 获取该时区的当前日期和时间")
    public Function<TimeService.Request, TimeService.Response> getTimeFunction(
            TimeService timeService) {
        return timeService::getTimeByZoneId;
    }
}
