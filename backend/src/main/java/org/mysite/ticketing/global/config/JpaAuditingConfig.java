package org.mysite.ticketing.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * BaseTimeEntity의 @CreatedDate, @LastModifiedDate가 동작하도록 JPA Auditing을 켠다.
 * (TicketingApplication에 붙이지 않고 분리한 이유: Controller만 띄우는 슬라이스 테스트에서 JPA 설정 때문에 실패하지 않도록)
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
