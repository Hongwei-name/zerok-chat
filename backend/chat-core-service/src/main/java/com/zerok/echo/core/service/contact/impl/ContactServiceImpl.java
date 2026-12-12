package com.zerok.echo.core.service.contact.impl;

import com.zerok.echo.common.core.enums.FriendshipStatus;
import com.zerok.echo.common.core.enums.UserStatus;
import com.zerok.echo.core.domain.vo.ContactVO;
import com.zerok.echo.core.mapper.ContactMapper;
import com.zerok.echo.core.service.contact.ContactService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ContactServiceImpl implements ContactService {
    private final ContactMapper contactMapper;

    public ContactServiceImpl(ContactMapper contactMapper) {
        this.contactMapper = contactMapper;
    }

    @Override
    public List<ContactVO> listContacts(Long userId) {
        return contactMapper.listAcceptedContacts(userId,
                FriendshipStatus.ACCEPTED.getValue(), UserStatus.ACTIVE.getValue());
    }
}
