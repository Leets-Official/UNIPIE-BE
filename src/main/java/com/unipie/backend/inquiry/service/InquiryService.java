package com.unipie.backend.inquiry.service;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.inquiry.dto.CreateInquiryRequest;
import com.unipie.backend.inquiry.dto.InquiryCreatedResponse;
import com.unipie.backend.inquiry.entity.Inquiry;
import com.unipie.backend.inquiry.repository.InquiryRepository;
import com.unipie.backend.member.repository.MemberRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InquiryService {
    private final InquiryRepository inquiries;
    private final MemberRepository members;
    private final Clock clock;

    public InquiryService(InquiryRepository inquiries, MemberRepository members, Clock clock) {
        this.inquiries = inquiries;
        this.members = members;
        this.clock = clock;
    }

    @Transactional
    public InquiryCreatedResponse create(long memberId, CreateInquiryRequest request) {
        members.lockActive(memberId).orElseThrow(ApiError.UNAUTHENTICATED::exception);
        var inquiry =
                inquiries.save(new Inquiry(memberId, request.title(), request.message(), LocalDateTime.now(clock)));
        return new InquiryCreatedResponse(inquiry.getId());
    }
}
