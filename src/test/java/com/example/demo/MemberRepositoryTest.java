package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class DemoApplicationTests {

    @Autowired
    private MemberRepository memberRepository;

    @Test
    void contextLoadsAndSaveMember() {
        Member saved = memberRepository.save(new Member("테스트유저", "test@example.com"));
        assertThat(saved.getId()).isNotNull();
        assertThat(memberRepository.findAll()).isNotEmpty();
    }
}