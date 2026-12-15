-- 운영 DB에 자동 적용하지 않는다. 적용 전 백업 후 대상 DB를 확인한다.
-- 신청 원본의 모든 컬럼을 가져오되 행, AUTO_INCREMENT, 외래 키는 복제하지 않는다.
-- id는 원본 신청 번호다. 같은 신청을 두 번 기록할 수 없다.
CREATE TABLE IF NOT EXISTS inquiries_his (
    deleted_by VARCHAR(191) NOT NULL,
    deleted_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_inquiries_his_company_time (company_id, deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
AS SELECT i.*, '' AS deleted_by, CURRENT_TIMESTAMP AS deleted_at
   FROM inquiries i WHERE 1 = 0;
