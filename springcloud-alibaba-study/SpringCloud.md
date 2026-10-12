# SpringCloud Alibaba 学习笔记

# SpringCloudAlibaba 的作用

Spring Cloud Alibaba 致力于提供微服务开发的一站式解决方案。此项目包含开发分布式应用微服务的必需组件，  
方便开发者通过 Spring Cloud 编程模型轻松使用这些组件来开发分布式应用服务。

**SpringCloud Alibaba 文档地址 https://sca.aliyun.com/**

## 关于 Spring Cloud

Spring Cloud 本身并不是一个开箱即用的框架，它是一套微服务规范，共有两代实现。  
Spring Cloud Netflix 是 Spring Cloud 的第一代实现，主要由 Eureka、Ribbon、Feign、Hystrix 等组件组成。  
Spring Cloud Alibaba 是 Spring Cloud 的第二代实现，主要由 Nacos、Sentinel、Seata 等组件组成。

## 组件版本关系

根据官方文档
![img.png](img.png)

## Nacos
### 服务发现 

服务发现是微服务架构中的重要组件，Spring Cloud Alibaba 提供了两种服务发现的实现，Nacos。

**依赖**

~~~xml

<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
</dependency>
~~~

**yml配置**

~~~yaml
spring:
  application:
    name: application-name
  cloud:
    nacos:
      server-addr: 127.0.0.1:8848
      username: nacos
      password: 123456
      config:
        import-check:
          enabled: false
      discovery:
        enabled: true
        namespace:
          group: DEFAULT_GROUP
~~~

![img_1.png](img_1.png)

### 服务配置

*依赖*
~~~yaml
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
</dependency>
~~~



## 服务之间的通信

### OpenFeign

OpenFeign 是一个声明式的 Web 服务客户端，它使得编写 Web 服务客户端变得更加容易。

#### 使用方式

* 在调用方添加依赖

~~~xml
<!--openfeign 服务间调用-->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
        <!--loadbalancer 负载均衡（Feign 按服务名调用必需）-->
<dependency>
<groupId>org.springframework.cloud</groupId>
<artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>
~~~

* 在调用方启动类添加@EnableFeignClients

~~~java

@SpringBootApplication
@EnableFeignClients
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
~~~

* 在调用方创建接口并添加@FeignClient注解

~~~java

@FeignClient(name = "service-name")
public interface UserService {
    @GetMapping("/user")
    String getUser();
}
~~~

* 被调用服务中正常写接口

~~~
@RestController
public class UserController {
    @GetMapping("/user")
    public String getUser() {
        return "user";
    }
}
~~~

### dubbo

Dubbo 是一款高性能的 RPC 框架，服务之间通过共享接口以“调用本地方法”的方式通信，性能优于基于 HTTP 的 OpenFeign。

#### 与 OpenFeign 的区别

- OpenFeign：基于 HTTP + JSON，无需共享接口，各服务独立。
- Dubbo：基于 RPC 协议（tri/dubbo），需要提供者与消费者共享同一个接口，并额外开放 RPC 端口。

#### 使用方式

* 新建共享接口模块（如 springcloud-api），提供者与消费者都依赖它

~~~java
public interface CommonService {
    String hello(String name);
}
~~~

* 父 pom 中管理 Dubbo 版本

~~~xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.apache.dubbo</groupId>
            <artifactId>dubbo-bom</artifactId>
            <version>3.3.5</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
~~~

* 提供者与消费者都添加依赖

~~~xml
<dependency>
    <groupId>org.apache.dubbo</groupId>
    <artifactId>dubbo-spring-boot-starter</artifactId>
</dependency>
<dependency>
    <groupId>org.apache.dubbo</groupId>
    <artifactId>dubbo-nacos-spring-boot-starter</artifactId>
</dependency>
~~~

* 提供者实现接口并加 @DubboService，启动类加 @EnableDubbo

~~~java
@DubboService
public class CommonServiceImpl implements CommonService {
    @Override
    public String hello(String name) {
        return "Hello " + name;
    }
}
~~~

* 消费者用 @DubboReference 注入接口

~~~java
@RestController
@RequestMapping("/order")
public class OrderController {
    @DubboReference
    private CommonService commonService;

    @GetMapping("/call-common")
    public String callCommon(@RequestParam("name") String name) {
        return commonService.hello(name);
    }
}
~~~

* yml 配置（提供者与消费者的 dubbo.protocol.port 不能相同）

~~~yaml
dubbo:
  application:
    name: common-demo
  protocol:
    name: tri
    port: 20880
  registry:
    address: nacos://127.0.0.1:8848
    username: nacos
    password: 123456
  scan:
    base-packages: com.lg
~~~