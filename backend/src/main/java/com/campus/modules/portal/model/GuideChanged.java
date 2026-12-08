package com.campus.modules.portal.model;
import com.campus.modules.portal.dto.PortalModels.GuideView;
/** Synchronous event: knowledge synchronization joins the publishing transaction. */
public record GuideChanged(GuideView version,boolean published,String actorId){}
