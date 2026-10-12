package com.lg.openfiendemo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @PackageName: com.lg.openfiendemo
 * @ClassName: CommonController
 * @Description: 通用服务提供者接口，供其他服务通过 OpenFeign 调用
 * @author: lg
 * @data: 2026/9/22 16:41
 */
@RestController
@RequestMapping("/common")
public class CommonController {
    @GetMapping("/hello")
    public String hello(@RequestParam("name") String name) {
        return "Hello " + name + "，来自 common-demo (port 8432)";
    }
}
