package com.zerok.echo.core.controller;

import com.zerok.echo.core.config.BearerAuthenticationFilter;
import com.zerok.echo.core.domain.vo.ContactVO;
import com.zerok.echo.core.service.contact.ContactService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contacts")
public class ContactController {
    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping
    public List<ContactVO> listContacts(
            @RequestAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE) Long userId) {
        return contactService.listContacts(userId);
    }
}
