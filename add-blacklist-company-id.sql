-- 기존 차단 여부와 화이트리스트는 변경하지 않는 스키마 마이그레이션.
-- 대상 DB와 companies.id 타입/정렬 규칙을 확인하고 blacklist를 백업한 뒤 실행한다.
-- 기본값은 NULL이다. 신규 기록의 업체는 수집 시점에 확인한 업체 ID로 지정해야 한다.
-- 과거 기록의 소속 지정은 별도 작업이다. 백업에서 확정한 blacklist ID에 한해서만 실행한다.
-- DDL은 암묵적으로 커밋되므로 데이터 UPDATE 트랜잭션과 분리한다.
ALTER TABLE blacklist
    ADD COLUMN IF NOT EXISTS company_id VARCHAR(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
    ADD INDEX IF NOT EXISTS idx_blacklist_company_type_date (company_id, list_type, detected_at, id),
    ALGORITHM=INPLACE, LOCK=NONE;
