/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectEntryFolderTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.Team;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.TeamLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.cms.site.initializer.util.CMSDefaultPermissionUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Patrick Yeo
 */
@RunWith(Arquillian.class)
public class PermissionsComponentSectionFragmentRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_depotEntry = _depotEntryLocalService.addDepotEntry(
			Collections.singletonMap(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()),
			null, DepotConstants.TYPE_SPACE,
			new ServiceContext() {
				{
					setCompanyId(TestPropsValues.getCompanyId());
					setUserId(TestPropsValues.getUserId());
				}
			});
	}

	@Test
	@TestInfo("LPD-116791")
	public void testGetProps() throws Exception {
		ObjectEntryFolder objectEntryFolder = _addObjectEntryFolder(
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS);

		Role depotRole = RoleTestUtil.addRole(RoleConstants.TYPE_DEPOT);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_GROUP_TEMPLATE, "0", depotRole.getRoleId(),
			ActionKeys.DELETE);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ActionKeys.UPDATE);
		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(_depotEntry.getGroupId()), role.getRoleId(),
			ActionKeys.VIEW);

		Team team = _teamLocalService.addTeam(
			TestPropsValues.getUserId(), _depotEntry.getGroupId(),
			RandomTestUtil.randomString(), null,
			ServiceContextTestUtil.getServiceContext());

		String redirect = RandomTestUtil.randomString();

		Map<String, Object> props = _getProps(
			ObjectEntryFolder.class.getName(),
			objectEntryFolder.getObjectEntryFolderId(), redirect);

		Map<String, Map<String, Object>[]> actions =
			(Map<String, Map<String, Object>[]>)props.get("actions");

		Assert.assertEquals(
			SetUtil.fromArray(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES,
				"OBJECT_ENTRY_FOLDERS"),
			actions.keySet());

		_assertActions(
			actions.get("OBJECT_ENTRY_FOLDERS"),
			ObjectEntryFolder.class.getName());
		_assertActions(
			actions.get(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS),
			_getObjectDefinitionClassName("L_CMS_BASIC_WEB_CONTENT"));
		_assertActions(
			actions.get(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES),
			_getObjectDefinitionClassName("L_CMS_BASIC_DOCUMENT"));

		Assert.assertEquals(redirect, props.get("backURL"));
		Assert.assertEquals(
			ObjectEntryFolder.class.getName(), props.get("className"));
		Assert.assertEquals(
			objectEntryFolder.getObjectEntryFolderId(), props.get("classPK"));
		Assert.assertEquals(
			Arrays.asList("subfolders", "contents"),
			props.get("defaultSections"));

		Map<String, Map<String, Object>> roles = new HashMap<>();

		for (Map<String, Object> roleMap :
				(Map<String, Object>[])props.get("roles")) {

			roles.put((String)roleMap.get("key"), roleMap);
		}

		Assert.assertFalse(roles.containsKey(RoleConstants.ADMINISTRATOR));
		Assert.assertFalse(
			roles.containsKey(DepotRolesConstants.ASSET_LIBRARY_OWNER));
		Assert.assertFalse(
			roles.containsKey(DepotRolesConstants.DESIGN_LIBRARY_OWNER));
		Assert.assertTrue(roles.containsKey(RoleConstants.GUEST));

		Role teamRole = team.getRole();

		Assert.assertTrue(roles.containsKey(teamRole.getName()));

		Map<String, Object> depotRoleMap = roles.get(depotRole.getName());

		Assert.assertArrayEquals(
			new String[] {ActionKeys.DELETE},
			(String[])depotRoleMap.get("actions"));

		Map<String, Object> roleMap = roles.get(role.getName());

		Assert.assertEquals(
			SetUtil.fromArray(ActionKeys.UPDATE, ActionKeys.VIEW),
			SetUtil.fromArray((String[])roleMap.get("actions")));
	}

	@Test
	@TestInfo("LPD-116792")
	public void testGetPropsDefaultPermissions() throws Exception {
		Group group = _depotEntry.getGroup();

		JSONObject spaceJSONObject = _updateDefaultPermissions(
			group.getExternalReferenceCode(), DepotEntry.class.getName(),
			JSONUtil.put(
				"OBJECT_ENTRY_FOLDERS",
				JSONUtil.put(
					RoleConstants.GUEST, JSONUtil.put(ActionKeys.VIEW))));

		Map<String, Object> props = _getProps(
			DepotEntry.class.getName(), _depotEntry.getDepotEntryId(),
			RandomTestUtil.randomString());

		Assert.assertEquals(
			spaceJSONObject.toMap(), props.get("defaultPermissions"));

		ObjectEntryFolder objectEntryFolder = _addObjectEntryFolder(
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS);

		JSONObject contentsJSONObject = JSONUtil.put(
			RoleConstants.USER,
			JSONUtil.putAll(ActionKeys.UPDATE, ActionKeys.VIEW));

		JSONObject folderJSONObject = _updateDefaultPermissions(
			objectEntryFolder.getExternalReferenceCode(),
			ObjectEntryFolder.class.getName(),
			JSONUtil.put(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
				contentsJSONObject));

		props = _getProps(
			ObjectEntryFolder.class.getName(),
			objectEntryFolder.getObjectEntryFolderId(),
			RandomTestUtil.randomString());

		Assert.assertEquals(
			folderJSONObject.toMap(), props.get("defaultPermissions"));

		ObjectEntry objectEntry = _addObjectEntry(
			objectEntryFolder.getObjectEntryFolderId());

		props = _getProps(
			objectEntry.getModelClassName(), objectEntry.getObjectEntryId(),
			RandomTestUtil.randomString());

		Assert.assertEquals(
			contentsJSONObject.toMap(), props.get("defaultPermissions"));
	}

	@Test
	@TestInfo("LPD-114063")
	public void testGetPropsWithDepotEntry() throws Exception {
		Map<String, Object> props = _getProps(
			DepotEntry.class.getName(), _depotEntry.getDepotEntryId(),
			RandomTestUtil.randomString());

		Map<String, Map<String, Object>[]> actions =
			(Map<String, Map<String, Object>[]>)props.get("actions");

		Assert.assertEquals(
			SetUtil.fromArray(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES,
				"OBJECT_ENTRY_FOLDERS", "SPACE"),
			actions.keySet());

		_assertActions(actions.get("SPACE"), DepotEntry.class.getName());
	}

	@Test
	@TestInfo("LPD-116791")
	public void testGetPropsWithFilesObjectEntryFolder() throws Exception {
		ObjectEntryFolder objectEntryFolder = _addObjectEntryFolder(
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES);

		Map<String, Object> props = _getProps(
			ObjectEntryFolder.class.getName(),
			objectEntryFolder.getObjectEntryFolderId(),
			RandomTestUtil.randomString());

		Assert.assertEquals(
			Arrays.asList("subfolders", "files"), props.get("defaultSections"));
	}

	@Test
	@TestInfo("LPD-116791")
	public void testGetPropsWithObjectEntry() throws Exception {
		ObjectEntry objectEntry = _addObjectEntry(
			_getRootObjectEntryFolderId(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS));

		Map<String, Object> props = _getProps(
			objectEntry.getModelClassName(), objectEntry.getObjectEntryId(),
			RandomTestUtil.randomString());

		Map<String, Map<String, Object>[]> actions =
			(Map<String, Map<String, Object>[]>)props.get("actions");

		Assert.assertEquals(
			Collections.singleton(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS),
			actions.keySet());

		_assertActions(
			actions.get(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS),
			objectEntry.getModelClassName());

		Assert.assertEquals(
			Collections.emptyList(), props.get("defaultSections"));
		Assert.assertArrayEquals(
			new Map[0], (Map<String, Object>[])props.get("roles"));
	}

	@Test
	@TestInfo("LPD-116791")
	public void testGetPropsWithUnregisteredClassName() throws Exception {
		Assert.assertThrows(
			PrincipalException.class,
			() -> _getProps(
				RandomTestUtil.randomString(), RandomTestUtil.randomLong(),
				RandomTestUtil.randomString()));
	}

	@Test
	@TestInfo("LPD-116791")
	public void testGetPropsWithoutPermissions() throws Exception {
		ObjectEntryFolder objectEntryFolder = _addObjectEntryFolder(
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS);

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _getProps(
						ObjectEntryFolder.class.getName(),
						objectEntryFolder.getObjectEntryFolderId(),
						RandomTestUtil.randomString()));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.PERMISSIONS},
				mustHavePermission.actionId);
			Assert.assertEquals(
				objectEntryFolder.getObjectEntryFolderId(),
				mustHavePermission.resourceId);
			Assert.assertEquals(
				ObjectEntryFolder.class.getName(),
				mustHavePermission.resourceName);
		}
	}

	@FeatureFlag("LPD-114063")
	@Test
	@TestInfo("LPD-116791")
	public void testRenderWithoutClassPK() throws Exception {
		Group group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		MockHttpServletRequest mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
				group,
				_layoutLocalService.getLayoutByFriendlyURL(
					group.getGroupId(), false, "/permissions"));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_fragmentRenderer.render(
			new DefaultFragmentRendererContext(null), mockHttpServletRequest,
			mockHttpServletResponse);

		Assert.assertEquals(
			_portal.getLayoutFullURL(
				_layoutLocalService.getLayoutByFriendlyURL(
					group.getGroupId(), false, "/home"),
				(ThemeDisplay)mockHttpServletRequest.getAttribute(
					WebKeys.THEME_DISPLAY)),
			mockHttpServletResponse.getRedirectedUrl());
	}

	private ObjectEntry _addObjectEntry(long objectEntryFolderId)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", TestPropsValues.getCompanyId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setAttribute(
			"friendlyUrlMap", new HashMap<String, String>());

		return _objectEntryLocalService.addObjectEntry(
			_depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), objectEntryFolderId,
			"en_US",
			HashMapBuilder.<String, Serializable>put(
				"content_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			serviceContext);
	}

	private ObjectEntryFolder _addObjectEntryFolder(
			String rootObjectEntryFolderExternalReferenceCode)
		throws Exception {

		return ObjectEntryFolderTestUtil.addObjectEntryFolder(
			_depotEntry.getGroupId(),
			_getRootObjectEntryFolderId(
				rootObjectEntryFolderExternalReferenceCode));
	}

	private void _assertActions(
		Map<String, Object>[] actions, String className) {

		Assert.assertEquals(
			ResourceActionsUtil.getResourceActions(className),
			TransformUtil.transformToList(
				actions, action -> (String)action.get("key")));
	}

	private String _getObjectDefinitionClassName(String externalReferenceCode)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					externalReferenceCode, TestPropsValues.getCompanyId());

		return objectDefinition.getClassName();
	}

	private Map<String, Object> _getProps(
			String className, long classPK, String redirect)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter("className", className);
		mockHttpServletRequest.setParameter("classPK", String.valueOf(classPK));
		mockHttpServletRequest.setParameter("redirect", redirect);

		return ReflectionTestUtil.invoke(
			_fragmentRenderer, "getProps",
			new Class<?>[] {
				FragmentRendererContext.class, HttpServletRequest.class
			},
			null, mockHttpServletRequest);
	}

	private long _getRootObjectEntryFolderId(String externalReferenceCode)
		throws Exception {

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					externalReferenceCode, _depotEntry.getGroupId(),
					_depotEntry.getCompanyId());

		return objectEntryFolder.getObjectEntryFolderId();
	}

	private JSONObject _updateDefaultPermissions(
			String classExternalReferenceCode, String className,
			JSONObject defaultPermissionsJSONObject)
		throws Exception {

		ObjectEntry objectEntry = CMSDefaultPermissionUtil.fetchObjectEntry(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			classExternalReferenceCode, className, _filterFactory);

		String externalReferenceCode = null;

		if (objectEntry != null) {
			externalReferenceCode = objectEntry.getExternalReferenceCode();
		}

		CMSDefaultPermissionUtil.addOrUpdateObjectEntry(
			externalReferenceCode, TestPropsValues.getCompanyId(),
			TestPropsValues.getUserId(), classExternalReferenceCode, className,
			defaultPermissionsJSONObject, _depotEntry.getGroupId(), null);

		return defaultPermissionsJSONObject;
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject(filter = "filter.factory.key=default")
	private FilterFactory<Predicate> _filterFactory;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.fragment.renderer.PermissionsComponentSectionFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private TeamLocalService _teamLocalService;

}