package com.zerok.echo.core.service.contact;

import com.zerok.echo.core.domain.vo.ContactVO;

import java.util.List;

public interface ContactService {
    List<ContactVO> listContacts(Long userId);
}
