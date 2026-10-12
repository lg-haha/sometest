package com.lg.demo;

import com.lg.openfien.CommonServiceClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @PackageName: com.lg.demo
 * @ClassName: OrderController
 * @Description:
 * @author: lg
 * @data: 2026/9/22 16:45
 */
@RestController
@RequestMapping("/order")
public class OrderController {
    private final CommonServiceClient commonServiceClient;

    public OrderController(CommonServiceClient commonServiceClient) {
        this.commonServiceClient = commonServiceClient;
    }

    @GetMapping("/call-common")
    public String callCommon(@RequestParam("name") String name) {
        return "order-test 调用结果 -> " + commonServiceClient.hello(name);
    }

}
