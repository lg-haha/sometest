package com.lg.openfien;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * @PackageName: com.lg.openfiendemo
 * @ClassName: CommonServiceClient
 * @Description:
 * @author: lg
 * @data: 2026/9/22 16:44
 */
@FeignClient(name = "common-demo")
public interface CommonServiceClient {
    @GetMapping("/common/hello")
    String hello(@RequestParam("name") String name);
}
