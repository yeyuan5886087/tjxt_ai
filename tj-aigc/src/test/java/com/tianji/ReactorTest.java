package com.tianji;

import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

public class ReactorTest {

    @Test
    public void test() {
        // 创建 Flux
        Flux<String> flux = Flux.just("苹果", "香蕉", "葡萄", "面条") // 0.1- 创建一个包含四个元素的 Flux
                .filter(s -> !s.equals("面条")) // 0.2- 开始处理前，过滤掉某些元素：面条
                .doFirst(() -> System.out.println("开始处理......")) // 1- 在所有元素开始处理前  打印信息

                .doOnNext(s -> System.out.println("当前元素: " + s)) // 2- 在每个元素被处理前 打印信息
                .takeWhile(s -> "苹果".equals(s)) // 3- 在每个元素被处理时进行判断，为true才会接着向下处理，否则直接结束整个流处理
                .map(s -> { // 4- 对每个元素进行数据处理
                    return switch (s) {
                        case "苹果" -> "苹果是红色的";
                        case "香蕉" -> "香蕉是黄色的";
                        case "葡萄" -> "葡萄是紫色的";
                        default -> "未知水果";
                    };
                })
                .doOnComplete(() -> System.out.println("处理完成......")) // 6- 在所有元素处理完成时 打印信息
                .concatWith(Flux.just("[END]")); // 7- 在最后添加一个元素并被订阅消费
        // 订阅消费
        flux.subscribe(s -> System.out.println("消费者: " + s));  // 5- 在每个元素被处理后 打印信息
    }
}
